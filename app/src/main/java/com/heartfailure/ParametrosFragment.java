package com.heartfailure;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.heartfailure.controller.AuthController;
import com.heartfailure.controller.MonitorizacionController;
import com.heartfailure.model.EvaluadorClinico;
import com.heartfailure.model.LecturaPaciente;
import com.heartfailure.model.Usuario;

import java.util.Locale;
import java.util.Random;

/**
 * Vista de parámetros biomédicos del paciente con simulación periódica cada 3s,
 * evaluación clínica delegada a EvaluadorClinico y envío mediante MonitorizacionController.
 */
public class ParametrosFragment extends Fragment {
    private static final long INTERVALO_SIMULACION_MS = 3000L;

    private AuthController authController;
    private MonitorizacionController monitorizacionController;
    private String nombrePacienteActual = "Paciente";

    private final Handler temporizador = new Handler(Looper.getMainLooper());
    private final Random aleatorio = new Random();

    // Vistas del bloque de estado general
    private LinearLayout contenedorEstadoPaciente;
    private ImageView iconoEstadoPaciente;
    private TextView textoEstadoPacienteTitulo;
    private TextView textoEstadoPacienteDesc;

    // Vistas de actividad cardíaca
    private TextView textoEstadoSenal;
    private TextView textoValorBpm;

    // Vistas de movimiento
    private TextView textoEstadoMovimiento;
    private TextView textoEjesAcelerometro;

    // Vistas de postura
    private TextView etiquetaEstadoPostura;
    private TextView textoValorPostura;

    private final Runnable tareaSimulacion = new Runnable() {
        @Override
        public void run() {
            if (!isAdded() || getView() == null) return;
            generarDatosSimulados();
            temporizador.postDelayed(this, INTERVALO_SIMULACION_MS);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup contenedor,
                             @Nullable Bundle estadoGuardado) {
        return inflador.inflate(R.layout.fragment_parametros, contenedor, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estadoGuardado) {
        super.onViewCreated(vista, estadoGuardado);

        authController = new AuthController(requireContext());
        monitorizacionController = new MonitorizacionController();

        contenedorEstadoPaciente = vista.findViewById(R.id.contenedorEstadoPaciente);
        iconoEstadoPaciente = vista.findViewById(R.id.iconoEstadoPaciente);
        textoEstadoPacienteTitulo = vista.findViewById(R.id.textoEstadoPacienteTitulo);
        textoEstadoPacienteDesc = vista.findViewById(R.id.textoEstadoPacienteDesc);

        textoEstadoSenal = vista.findViewById(R.id.textoEstadoSenal);
        textoValorBpm = vista.findViewById(R.id.textoValorBpm);

        textoEstadoMovimiento = vista.findViewById(R.id.textoEstadoMovimiento);
        textoEjesAcelerometro = vista.findViewById(R.id.textoEjesAcelerometro);

        etiquetaEstadoPostura = vista.findViewById(R.id.etiquetaEstadoPostura);
        textoValorPostura = vista.findViewById(R.id.textoValorPostura);

        String emailActual = authController.obtenerEmailActual();
        if (!emailActual.isEmpty()) {
            nombrePacienteActual = emailActual;
        }

        authController.obtenerPerfilUsuarioActual(new AuthController.UsuarioCallback() {
            @Override
            public void onUsuarioCargado(@NonNull Usuario usuario) {
                if (!isAdded()) return;
                if (usuario.getNombre() != null && !usuario.getNombre().isEmpty()) {
                    nombrePacienteActual = usuario.getNombre();
                }
            }

            @Override
            public void onError(@NonNull String mensaje) {
                // Mantiene el correo o "Paciente" como respaldo
            }
        });

        // Genera la primera lectura inmediatamente al abrir la pantalla
        generarDatosSimulados();
    }

    private void generarDatosSimulados() {
        if (!isAdded() || getContext() == null) return;

        int bpm;
        int anguloPostura;
        int tipoMovimiento; // 0 = En reposo, 1 = Baja actividad, 2 = Actividad moderada

        // 30% de probabilidad de simular un episodio de malestar combinado para probar la alerta
        boolean simularEpisodioCritico = aleatorio.nextInt(10) < 3;

        if (simularEpisodioCritico) {
            bpm = 122 + aleatorio.nextInt(25); // 122 - 146 BPM
            anguloPostura = 32 + aleatorio.nextInt(25); // 32° - 56° (inclinado / caída)
            tipoMovimiento = 0; // En reposo (inmóvil)
        } else {
            bpm = 62 + aleatorio.nextInt(45); // 62 - 106 BPM
            anguloPostura = aleatorio.nextInt(28); // 0° - 27°
            tipoMovimiento = aleatorio.nextInt(3); // 0, 1 o 2
        }

        // 1. Actualizar tarjeta cardíaca
        textoValorBpm.setText(String.valueOf(bpm));
        boolean pulsoAlterado = EvaluadorClinico.esPulsoAlterado(bpm);
        if (pulsoAlterado) {
            textoEstadoSenal.setText(R.string.parametros_cardiaco_senal_alta);
            textoEstadoSenal.setTextColor(Color.parseColor("#FF6B6B"));
        } else {
            textoEstadoSenal.setText(R.string.parametros_cardiaco_senal_estable);
            textoEstadoSenal.setTextColor(Color.parseColor("#D4EC78"));
        }

        // 2. Actualizar tarjeta de movimiento
        double ejeX;
        double ejeY;
        double ejeZ;
        boolean sinMovimiento = (tipoMovimiento == 0);

        if (tipoMovimiento == 0) {
            textoEstadoMovimiento.setText(R.string.parametros_movimiento_reposo);
            ejeX = 0.01 + (aleatorio.nextDouble() * 0.02);
            ejeY = 0.01 + (aleatorio.nextDouble() * 0.02);
            ejeZ = 0.98 + (aleatorio.nextDouble() * 0.02);
        } else if (tipoMovimiento == 1) {
            textoEstadoMovimiento.setText(R.string.parametros_movimiento_baja);
            ejeX = 0.05 + (aleatorio.nextDouble() * 0.08);
            ejeY = 0.04 + (aleatorio.nextDouble() * 0.07);
            ejeZ = 0.95 + (aleatorio.nextDouble() * 0.05);
        } else {
            textoEstadoMovimiento.setText(R.string.parametros_movimiento_activo);
            ejeX = 0.18 + (aleatorio.nextDouble() * 0.25);
            ejeY = 0.15 + (aleatorio.nextDouble() * 0.20);
            ejeZ = 0.85 + (aleatorio.nextDouble() * 0.15);
        }

        textoEjesAcelerometro.setText(String.format(Locale.getDefault(),
                "X %.2f g · Y %.2f g · Z %.2f g", ejeX, ejeY, ejeZ));

        // 3. Actualizar tarjeta de postura
        boolean posturaInclinada = EvaluadorClinico.esPosturaInclinada(anguloPostura);
        if (posturaInclinada) {
            etiquetaEstadoPostura.setText(R.string.parametros_postura_revisar);
            etiquetaEstadoPostura.setBackgroundColor(Color.parseColor("#F5C67E"));
            textoValorPostura.setText(getString(R.string.parametros_postura_inclinada) + " · " + anguloPostura + "°");
        } else {
            etiquetaEstadoPostura.setText(R.string.parametros_postura_ok);
            etiquetaEstadoPostura.setBackgroundColor(Color.parseColor("#D4EC78"));
            textoValorPostura.setText(getString(R.string.parametros_postura_erguida) + " · " + anguloPostura + "°");
        }

        // 4. Evaluar cruce de los 3 parámetros mediante EvaluadorClinico
        boolean pacientePasandoMal = EvaluadorClinico.esEpisodioCritico(bpm, anguloPostura, sinMovimiento);
        actualizarBloqueEstadoGeneral(pacientePasandoMal);

        enviarLecturaAlControlador(bpm, anguloPostura, textoEstadoMovimiento.getText().toString(), pacientePasandoMal);
    }

    private void actualizarBloqueEstadoGeneral(boolean pacientePasandoMal) {
        if (pacientePasandoMal) {
            contenedorEstadoPaciente.setBackgroundColor(Color.parseColor("#C62828"));
            iconoEstadoPaciente.setImageResource(R.drawable.ic_alerta);
            iconoEstadoPaciente.setColorFilter(Color.WHITE);
            textoEstadoPacienteTitulo.setText(R.string.parametros_estado_alerta_titulo);
            textoEstadoPacienteTitulo.setTextColor(Color.WHITE);
            textoEstadoPacienteDesc.setText(R.string.parametros_estado_alerta_desc);
            textoEstadoPacienteDesc.setTextColor(Color.WHITE);
        } else {
            int colorOscuro = Color.parseColor("#191E1B");
            contenedorEstadoPaciente.setBackgroundColor(Color.parseColor("#D4EC78"));
            iconoEstadoPaciente.setImageResource(R.drawable.ic_check);
            iconoEstadoPaciente.setColorFilter(colorOscuro);
            textoEstadoPacienteTitulo.setText(R.string.parametros_estado_ok_titulo);
            textoEstadoPacienteTitulo.setTextColor(colorOscuro);
            textoEstadoPacienteDesc.setText(R.string.parametros_estado_ok_desc);
            textoEstadoPacienteDesc.setTextColor(colorOscuro);
        }
    }

    private void enviarLecturaAlControlador(int bpm, int anguloPostura,
                                            String textoMovimiento, boolean enAlerta) {
        String uidPaciente = authController.obtenerUidActual();
        if (uidPaciente == null || !isAdded()) return;

        double latitud = 0.0;
        double longitud = 0.0;

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            LocationManager gestorUbicacion = (LocationManager)
                    requireContext().getSystemService(Context.LOCATION_SERVICE);
            if (gestorUbicacion != null) {
                Location ubicacion =
                        gestorUbicacion.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (ubicacion == null) {
                    ubicacion = gestorUbicacion.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                }
                if (ubicacion != null) {
                    latitud = ubicacion.getLatitude();
                    longitud = ubicacion.getLongitude();
                }
            }
        }

        LecturaPaciente lectura = new LecturaPaciente(
                uidPaciente,
                nombrePacienteActual,
                bpm,
                anguloPostura,
                textoMovimiento,
                enAlerta,
                latitud,
                longitud,
                0L
        );

        monitorizacionController.enviarLecturaPaciente(lectura);
    }

    @Override
    public void onResume() {
        super.onResume();
        temporizador.removeCallbacks(tareaSimulacion);
        temporizador.postDelayed(tareaSimulacion, INTERVALO_SIMULACION_MS);
    }

    @Override
    public void onPause() {
        temporizador.removeCallbacks(tareaSimulacion);
        super.onPause();
    }
}
