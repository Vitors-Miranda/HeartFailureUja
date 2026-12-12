package com.heartfailure;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

public class HomeFragment extends Fragment {
    private static final int PETICION_NOTIFICACIONES = 101;

    private TextView nombrePacienteTv;
    private TextView emailPacienteTv;

    private TextView sensorNombreTv;
    private TextView sensorIdTv;
    private LinearLayout sensorEstadoContainer;
    private TextView sensorEstadoTv;
    private TextView sensorBateriaTv;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Vincular vistas
        nombrePacienteTv = view.findViewById(R.id.inicioNombrePacienteTextView);
        emailPacienteTv = view.findViewById(R.id.inicioEmailPacienteTextView);

        sensorNombreTv = view.findViewById(R.id.inicioSensorNombreTextView);
        sensorIdTv = view.findViewById(R.id.inicioSensorIdTextView);
        sensorEstadoContainer = view.findViewById(R.id.inicioSensorEstadoContainer);
        sensorEstadoTv = view.findViewById(R.id.inicioSensorEstadoTextView);
        sensorBateriaTv = view.findViewById(R.id.inicioSensorBateriaTextView);

        Button btnReconectar = view.findViewById(R.id.inicioReconectarButton);
        btnReconectar.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Buscando sensor...", Toast.LENGTH_SHORT).show()
        );

        Button btnCerrarSesion = view.findViewById(R.id.inicioCerrarSesionButton);
        btnCerrarSesion.setOnClickListener(v -> cerrarSesion());

        // Cargar datos reales del usuario logueado y aplicar su rol 1:1
        cargarDatosUsuario();

        // Cargar datos ficticios iniciales (listos para reemplazar por BLE / Firestore)
        actualizarDatosSensor("Sensor Vital 01", "ID: SV-001 · Multiparámetro", true, 86);
    }

    private void cargarDatosUsuario() {
        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario != null) {
            emailPacienteTv.setText(usuario.getEmail());

            // Firestore (users/{uid})
            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(usuario.getUid())
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (!isAdded() || !doc.exists()) return;

                        String nombre = doc.getString("nombre");
                        if (nombre != null) {
                            nombrePacienteTv.setText(nombre);
                        }

                        // Configurar el rol 1:1 incluso si entró directo con sesión guardada
                        String rol = doc.getString("rol");
                        aplicarRolGenerico(rol);
                    });
        }
    }

    private void aplicarRolGenerico(@Nullable String rol) {
        if ("medico".equalsIgnoreCase(rol)) {
            // Pedir permiso de notificaciones en Android 13+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, PETICION_NOTIFICACIONES);
                }
            }
            FirebaseMessaging.getInstance().subscribeToTopic("medico_generico");
        } else {
            FirebaseMessaging.getInstance().unsubscribeFromTopic("medico_generico");
        }
    }

    private void cerrarSesion() {
        // Desuscribir del tópico médico para evitar recibir alertas tras cerrar sesión
        FirebaseMessaging.getInstance().unsubscribeFromTopic("medico_generico");

        // Cerrar sesión en Firebase Auth
        FirebaseAuth.getInstance().signOut();

        // Redirigir a LoginActivity limpiando el historial de pantallas
        // (Si tu clase de login tiene otro nombre, cámbialo aquí)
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

}