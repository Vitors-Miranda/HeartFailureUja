package com.heartfailure; // <-- CAMBIA ESTO POR EL PAQUETE DE TU APP

import android.graphics.Color;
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
import androidx.fragment.app.Fragment;

import java.util.Locale;
import java.util.Random;

public class ParametrosFragment extends Fragment {
    private String nombrePacienteActual = "Paciente";
    private static final long INTERVALO_MINIMO_ALERTA_MS = 15000L; // Evita enviar spam cada 3s
    private long ultimaAlertaEnviadaMs = 0L;
    private final com.google.firebase.firestore.FirebaseFirestore baseDatos =
            com.google.firebase.firestore.FirebaseFirestore.getInstance();
    private static final long INTERVALO_SIMULACION_MS = 3000L;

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
            if (!isAdded()) return;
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

        //cargar el nombre real del paciente
        com.google.firebase.auth.FirebaseUser usuarioActual =
                com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (usuarioActual != null) {
            if (usuarioActual.getEmail() != null) {
                nombrePacienteActual = usuarioActual.getEmail();
            }
            baseDatos.collection("users")
                    .document(usuarioActual.getUid())
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists() && doc.getString("nombre") != null) {
                            nombrePacienteActual = doc.getString("nombre");
                        }
                    });
        }

        // Genera la primera lectura inmediatamente al abrir la pantalla
        generarDatosSimulados();
    }

    private void generarDatosSimulados() {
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
        boolean pulsoAlterado = (bpm > 115 || bpm < 50);
        if (pulsoAlterado) {
            textoEstadoSenal.setText(R.string.parametros_cardiaco_senal_alta);
            textoEstadoSenal.setTextColor(Color.parseColor("#FF6B6B"));
        } else {
            textoEstadoSenal.setText(R.string.parametros_cardiaco_senal_estable);
            textoEstadoSenal.setTextColor(Color.parseColor("#D4EC78"));
        }

        // 2. Actualizar tarjeta de movimiento
        double ejeX, ejeY, ejeZ;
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
        boolean posturaInclinada = (anguloPostura >= 30);
        if (posturaInclinada) {
            etiquetaEstadoPostura.setText(R.string.parametros_postura_revisar);
            etiquetaEstadoPostura.setBackgroundColor(Color.parseColor("#F5C67E"));
            textoValorPostura.setText(getString(R.string.parametros_postura_inclinada) + " · " + anguloPostura + "°");
        } else {
            etiquetaEstadoPostura.setText(R.string.parametros_postura_ok);
            etiquetaEstadoPostura.setBackgroundColor(Color.parseColor("#D4EC78"));
            textoValorPostura.setText(getString(R.string.parametros_postura_erguida) + " · " + anguloPostura + "°");
        }

        // 4. Evaluar cruce de los 3 parámetros (Pulso alterado + Postura inclinada + Sin movimiento)
        boolean pacientePasandoMal = pulsoAlterado && posturaInclinada && sinMovimiento;
        actualizarBloqueEstadoGeneral(pacientePasandoMal);

        enviarEstadoAlFirestore(bpm, anguloPostura, textoEstadoMovimiento.getText().toString(), pacientePasandoMal);

    }

    private void actualizarBloqueEstadoGeneral(boolean pacientePasandoMal) {
        if (pacientePasandoMal) {
            // Caja ROJA con textos e icono blancos
            contenedorEstadoPaciente.setBackgroundColor(Color.parseColor("#C62828"));
            iconoEstadoPaciente.setImageResource(R.drawable.ic_alerta);
            iconoEstadoPaciente.setColorFilter(Color.WHITE);
            textoEstadoPacienteTitulo.setText(R.string.parametros_estado_alerta_titulo);
            textoEstadoPacienteTitulo.setTextColor(Color.WHITE);
            textoEstadoPacienteDesc.setText(R.string.parametros_estado_alerta_desc);
            textoEstadoPacienteDesc.setTextColor(Color.WHITE);
        } else {
            // Caja VERDE LIMA con textos e icono oscuros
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
    private void enviarEstadoAlFirestore(int bpm, int anguloPostura, String textoMovimiento, boolean enAlerta) {
        com.google.firebase.auth.FirebaseUser usuario =
                com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null) return;

        double latitud = 0.0;
        double longitud = 0.0;

        if (androidx.core.content.ContextCompat.checkSelfPermission(
                requireContext(), android.Manifest.permission.ACCESS_FINE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            android.location.LocationManager gestorUbicacion = (android.location.LocationManager)
                    requireContext().getSystemService(android.content.Context.LOCATION_SERVICE);
            if (gestorUbicacion != null) {
                android.location.Location ubicacion =
                        gestorUbicacion.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER);
                if (ubicacion == null) {
                    ubicacion = gestorUbicacion.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER);
                }
                if (ubicacion != null) {
                    latitud = ubicacion.getLatitude();
                    longitud = ubicacion.getLongitude();
                }
            }
        }

        java.util.Map<String, Object> datosPaciente = new java.util.HashMap<>();
        datosPaciente.put("pacienteId", usuario.getUid());
        datosPaciente.put("pacienteNombre", nombrePacienteActual);
        datosPaciente.put("bpm", bpm);
        datosPaciente.put("anguloPostura", anguloPostura);
        datosPaciente.put("movimiento", textoMovimiento);
        datosPaciente.put("enAlerta", enAlerta);
        datosPaciente.put("latitud", latitud);
        datosPaciente.put("longitud", longitud);

        // Solo actualiza marcaTiempo cuando hay alerta (y respetando 15s) para disparar la notificación al médico
        long ahora = System.currentTimeMillis();
        if (enAlerta && (ahora - ultimaAlertaEnviadaMs >= INTERVALO_MINIMO_ALERTA_MS)) {
            ultimaAlertaEnviadaMs = ahora;
            datosPaciente.put("marcaTiempo", ahora);

            // Guarda una copia permanente en el historial para la Home del médico
            baseDatos.collection("historial_alertas").add(datosPaciente);
        }

        // Guarda en el documento propio de este paciente: alertas/{uidPaciente}
        baseDatos.collection("alertas")
                .document(usuario.getUid())
                .set(datosPaciente, com.google.firebase.firestore.SetOptions.merge());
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