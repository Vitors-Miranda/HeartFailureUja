package com.heartfailure;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.heartfailure.controller.AuthController;
import com.heartfailure.controller.MonitorizacionController;
import com.heartfailure.model.LecturaPaciente;
import com.heartfailure.model.Usuario;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Vista de inicio que muestra información del usuario, datos del sensor/médico
 * para pacientes o el historial de alertas en tiempo real para médicos.
 */
public class HomeFragment extends Fragment {
    private static final int PETICION_NOTIFICACIONES = 101;

    private AuthController authController;
    private MonitorizacionController monitorizacionController;

    private TextView nombrePacienteTv;
    private TextView emailPacienteTv;

    // Bloques condicionales por rol
    private LinearLayout bloquePacienteSensor;
    private LinearLayout bloquePacienteDoctor;
    private LinearLayout bloqueMedicoHistorial;

    // Vistas del bloque Sensor (Paciente)
    private TextView sensorNombreTv;
    private TextView sensorIdTv;
    private LinearLayout sensorEstadoContainer;
    private TextView sensorEstadoTv;
    private TextView sensorBateriaTv;

    // Vistas del bloque Doctor (Paciente)
    private TextView doctorNombreTv;
    private TextView doctorContactoTv;

    // Vistas del bloque Historial (Médico)
    private TextView historialEstadoTv;
    private LinearLayout listaHistorialContainer;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authController = new AuthController(requireContext());
        monitorizacionController = new MonitorizacionController();

        nombrePacienteTv = view.findViewById(R.id.inicioNombrePacienteTextView);
        emailPacienteTv = view.findViewById(R.id.inicioEmailPacienteTextView);

        bloquePacienteSensor = view.findViewById(R.id.bloquePacienteSensor);
        bloquePacienteDoctor = view.findViewById(R.id.bloquePacienteDoctor);
        bloqueMedicoHistorial = view.findViewById(R.id.bloqueMedicoHistorial);

        sensorNombreTv = view.findViewById(R.id.inicioSensorNombreTextView);
        sensorIdTv = view.findViewById(R.id.inicioSensorIdTextView);
        sensorEstadoContainer = view.findViewById(R.id.inicioSensorEstadoContainer);
        sensorEstadoTv = view.findViewById(R.id.inicioSensorEstadoTextView);
        sensorBateriaTv = view.findViewById(R.id.inicioSensorBateriaTextView);

        doctorNombreTv = view.findViewById(R.id.inicioDoctorNombreTextView);
        doctorContactoTv = view.findViewById(R.id.inicioDoctorContactoTextView);

        historialEstadoTv = view.findViewById(R.id.inicioHistorialEstadoTextView);
        listaHistorialContainer = view.findViewById(R.id.inicioListaHistorialContainer);

        Button btnReconectar = view.findViewById(R.id.inicioReconectarButton);
        btnReconectar.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Buscando sensor...", Toast.LENGTH_SHORT).show()
        );

        Button btnCerrarSesion = view.findViewById(R.id.inicioCerrarSesionButton);
        btnCerrarSesion.setOnClickListener(v -> cerrarSesion());

        cargarDatosUsuario();

        actualizarDatosSensor("Sensor Vital 01", "ID: SV-001 · Multiparámetro", true, 86);
        actualizarDatosDoctor("Dr. García · Unidad Cardiología", "+34 600 123 456 · garcia.cardio@hospital.es");
    }

    private void cargarDatosUsuario() {
        if (!authController.haySesionActiva()) return;

        emailPacienteTv.setText(authController.obtenerEmailActual());

        authController.obtenerPerfilUsuarioActual(new AuthController.UsuarioCallback() {
            @Override
            public void onUsuarioCargado(@NonNull Usuario usuario) {
                if (!isAdded() || getView() == null) return;

                if (usuario.getNombre() != null && !usuario.getNombre().isEmpty()) {
                    nombrePacienteTv.setText(usuario.getNombre());
                }
                aplicarInterfazSegunRol(usuario.getRol());
            }

            @Override
            public void onError(@NonNull String mensaje) {
                if (!isAdded() || getView() == null) return;
                aplicarInterfazSegunRol("paciente");
            }
        });
    }

    private void aplicarInterfazSegunRol(@Nullable String rol) {
        authController.configurarSuscripcionTopico(rol);

        if ("medico".equalsIgnoreCase(rol)) {
            bloquePacienteSensor.setVisibility(View.GONE);
            bloquePacienteDoctor.setVisibility(View.GONE);
            bloqueMedicoHistorial.setVisibility(View.VISIBLE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, PETICION_NOTIFICACIONES);
            }
            escucharHistorialAlertas();
        } else {
            bloquePacienteSensor.setVisibility(View.VISIBLE);
            bloquePacienteDoctor.setVisibility(View.VISIBLE);
            bloqueMedicoHistorial.setVisibility(View.GONE);
            monitorizacionController.detenerEscuchaHistorial();
        }
    }

    private void escucharHistorialAlertas() {
        monitorizacionController.escucharHistorialAlertas(new MonitorizacionController.HistorialAlertasCallback() {
            @Override
            public void onHistorialActualizado(@NonNull List<LecturaPaciente> alertas) {
                if (!isAdded() || getView() == null) return;

                listaHistorialContainer.removeAllViews();

                if (alertas.isEmpty()) {
                    historialEstadoTv.setVisibility(View.VISIBLE);
                    historialEstadoTv.setText(R.string.inicio_historial_vacio);
                    return;
                }

                historialEstadoTv.setVisibility(View.GONE);
                SimpleDateFormat formatoFecha = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault());

                for (int i = 0; i < alertas.size(); i++) {
                    LecturaPaciente alerta = alertas.get(i);
                    long marcaTiempo = alerta.getMarcaTiempo();
                    String fechaTexto = marcaTiempo > 0
                            ? formatoFecha.format(new Date(marcaTiempo))
                            : "--/-- --:--";

                    String nombrePaciente = alerta.getPacienteNombre() != null
                            ? alerta.getPacienteNombre()
                            : "Paciente";

                    agregarFilaAlerta(
                            nombrePaciente,
                            alerta.getBpm(),
                            alerta.getAnguloPostura(),
                            fechaTexto,
                            i < alertas.size() - 1
                    );
                }
            }

            @Override
            public void onError(@NonNull String mensaje) {
                // Mantiene el estado actual de la interfaz ante fallo temporal de red
            }
        });
    }

    private void agregarFilaAlerta(String paciente, long bpm, long angulo, String fecha, boolean conSeparador) {
        LinearLayout fila = new LinearLayout(requireContext());
        fila.setOrientation(LinearLayout.VERTICAL);
        fila.setPadding(0, 8, 0, 8);

        // Línea superior: Nombre del paciente + Etiqueta roja de BPM
        LinearLayout lineaSuperior = new LinearLayout(requireContext());
        lineaSuperior.setOrientation(LinearLayout.HORIZONTAL);
        lineaSuperior.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvNombre = new TextView(requireContext());
        tvNombre.setText(paciente);
        tvNombre.setTextColor(Color.WHITE);
        tvNombre.setTextSize(15f);
        tvNombre.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams paramsNombre = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tvNombre.setLayoutParams(paramsNombre);

        TextView tvBadge = new TextView(requireContext());
        tvBadge.setText(bpm + " BPM");
        tvBadge.setTextColor(Color.WHITE);
        tvBadge.setBackgroundColor(Color.parseColor("#C62828"));
        tvBadge.setTextSize(11f);
        tvBadge.setTypeface(null, Typeface.BOLD);
        tvBadge.setPadding(16, 4, 16, 4);

        lineaSuperior.addView(tvNombre);
        lineaSuperior.addView(tvBadge);

        // Línea inferior: Postura + Fecha/Hora
        TextView tvDetalle = new TextView(requireContext());
        tvDetalle.setText(String.format(Locale.getDefault(),
                "Postura: %d° · Sin movimiento · %s", angulo, fecha));
        tvDetalle.setTextColor(Color.parseColor("#A8A8A8"));
        tvDetalle.setTextSize(12f);
        tvDetalle.setPadding(0, 6, 0, 0);

        fila.addView(lineaSuperior);
        fila.addView(tvDetalle);
        listaHistorialContainer.addView(fila);

        if (conSeparador) {
            View separador = new View(requireContext());
            LinearLayout.LayoutParams paramsSep = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 2);
            paramsSep.setMargins(0, 12, 0, 12);
            separador.setLayoutParams(paramsSep);
            separador.setBackgroundColor(Color.parseColor("#2E352F"));
            listaHistorialContainer.addView(separador);
        }
    }

    private void cerrarSesion() {
        authController.cerrarSesion();

        Intent intencion = new Intent(requireContext(), LogInActivity.class);
        intencion.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intencion);
        requireActivity().finish();
    }

    public void actualizarDatosSensor(String nombre, String idDetalle, boolean conectado, int bateriaPorcentaje) {
        sensorNombreTv.setText(nombre);
        sensorIdTv.setText(idDetalle);
        sensorBateriaTv.setText(bateriaPorcentaje + " %");

        if (conectado) {
            sensorEstadoTv.setText(R.string.inicio_sensor_connected);
            sensorEstadoContainer.setBackgroundColor(Color.parseColor("#D4EC78"));
        } else {
            sensorEstadoTv.setText(R.string.inicio_sensor_disconnected);
            sensorEstadoContainer.setBackgroundColor(Color.parseColor("#E0E0E0"));
        }
    }

    public void actualizarDatosDoctor(String nombreEspecialidad, String contacto) {
        doctorNombreTv.setText(nombreEspecialidad);
        doctorContactoTv.setText(contacto);
    }

    @Override
    public void onDestroyView() {
        if (monitorizacionController != null) {
            monitorizacionController.detenerEscuchaHistorial();
        }
        super.onDestroyView();
    }
}
