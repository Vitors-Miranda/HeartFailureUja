package com.heartfailure;

import android.graphics.Color;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;


public class HomeFragment extends Fragment {
    private TextView nombrePacienteTv;
    private TextView emailPacienteTv;

    private TextView sensorNombreTv;
    private TextView sensorIdTv;
    private LinearLayout sensorEstadoContainer;
    private TextView sensorEstadoTv;
    private TextView sensorBateriaTv;

    private TextView doctorNombreTv;
    private TextView doctorContactoTv;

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

        doctorNombreTv = view.findViewById(R.id.inicioDoctorNombreTextView);
        doctorContactoTv = view.findViewById(R.id.inicioDoctorContactoTextView);

        Button btnReconectar = view.findViewById(R.id.inicioReconectarButton);
        btnReconectar.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Buscando sensor...", Toast.LENGTH_SHORT).show()
        );

        // Cargar datos reales del paciente logueado
        cargarDatosPaciente();

        // Cargar datos ficticios iniciales (listos para reemplazar por BLE / Firestore)
        actualizarDatosSensor("Sensor Vital 01", "ID: SV-001 · Multiparámetro", true, 86);
        actualizarDatosDoctor("Dr. García · Unidad Cardiología", "+34 600 123 456 · garcia.cardio@hospital.es");
    }

    private void cargarDatosPaciente() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            emailPacienteTv.setText(user.getEmail());

            //  Firestore (users/{uid}):
            FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(user.getUid())
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists() && doc.getString("nombre") != null) {
                            nombrePacienteTv.setText(doc.getString("nombre"));
                        }
                    });
        }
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
}