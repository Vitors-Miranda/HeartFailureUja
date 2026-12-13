package com.heartfailure;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.heartfailure.controller.MonitorizacionController;
import com.heartfailure.model.LecturaPaciente;
import com.heartfailure.model.Usuario;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Vista clínica del médico para seguimiento en tiempo real de pacientes,
 * visualización de coordenadas en Google Maps y alertas globales.
 */
public class MedicoFragment extends Fragment implements OnMapReadyCallback {

    private MonitorizacionController monitorizacionController;
    private GoogleMap mapa;
    private Marker marcadorPaciente;
    private LatLng ultimaCoordenadaPaciente;

    private Spinner spinnerPacientes;
    private LinearLayout estadoContainer;
    private ImageView estadoIcono;
    private TextView estadoTitulo;
    private TextView estadoDesc;

    private TextView bpmTextView;
    private TextView badgeEstado;
    private TextView posturaTextView;
    private TextView movimientoTextView;
    private TextView coordenadasTextView;

    private final List<String> listaUidsPacientes = new ArrayList<>();
    private final List<String> listaNombresPacientes = new ArrayList<>();
    private ArrayAdapter<String> adaptadorSpinner;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup contenedor,
                             @Nullable Bundle estadoGuardado) {
        return inflador.inflate(R.layout.fragment_medico, contenedor, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estadoGuardado) {
        super.onViewCreated(vista, estadoGuardado);

        monitorizacionController = new MonitorizacionController();

        spinnerPacientes = vista.findViewById(R.id.medicoSpinnerPacientes);
        estadoContainer = vista.findViewById(R.id.medicoEstadoContainer);
        estadoIcono = vista.findViewById(R.id.medicoEstadoIcono);
        estadoTitulo = vista.findViewById(R.id.medicoEstadoTitulo);
        estadoDesc = vista.findViewById(R.id.medicoEstadoDesc);

        bpmTextView = vista.findViewById(R.id.medicoBpmTextView);
        badgeEstado = vista.findViewById(R.id.medicoBadgeEstado);
        posturaTextView = vista.findViewById(R.id.medicoPosturaTextView);
        movimientoTextView = vista.findViewById(R.id.medicoMovimientoTextView);
        coordenadasTextView = vista.findViewById(R.id.medicoCoordenadasTextView);

        Button btnCentrar = vista.findViewById(R.id.medicoCentrarButton);
        btnCentrar.setOnClickListener(v -> {
            if (mapa != null && ultimaCoordenadaPaciente != null) {
                mapa.animateCamera(CameraUpdateFactory.newLatLngZoom(ultimaCoordenadaPaciente, 16f));
            } else {
                Toast.makeText(requireContext(), R.string.medico_sin_gps, Toast.LENGTH_SHORT).show();
            }
        });

        configurarSpinner();

        SupportMapFragment fragmentoMapa = (SupportMapFragment)
                getChildFragmentManager().findFragmentById(R.id.medicoMapa);
        if (fragmentoMapa != null) {
            fragmentoMapa.getMapAsync(this);
        }

        cargarListaPacientes();
        iniciarEscuchaAlertasGlobales();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap mapaGoogle) {
        mapa = mapaGoogle;
        if (ultimaCoordenadaPaciente != null) {
            actualizarMarcadorMapa(ultimaCoordenadaPaciente, "Paciente");
        }
    }

    private void configurarSpinner() {
        listaNombresPacientes.clear();
        listaNombresPacientes.add(getString(R.string.medico_cargando_pacientes));
        adaptadorSpinner = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                listaNombresPacientes
        );
        adaptadorSpinner.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPacientes.setAdapter(adaptadorSpinner);

        spinnerPacientes.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int posicion, long id) {
                if (posicion >= 0 && posicion < listaUidsPacientes.size()) {
                    String uidSeleccionado = listaUidsPacientes.get(posicion);
                    escucharDatosPaciente(uidSeleccionado);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void cargarListaPacientes() {
        monitorizacionController.obtenerListaPacientes(new MonitorizacionController.PacientesCallback() {
            @Override
            public void onPacientesCargados(@NonNull List<Usuario> pacientes) {
                if (!isAdded() || getView() == null) return;

                listaUidsPacientes.clear();
                listaNombresPacientes.clear();

                for (Usuario paciente : pacientes) {
                    listaUidsPacientes.add(paciente.getUid());
                    listaNombresPacientes.add(paciente.obtenerNombreVisible());
                }

                if (listaUidsPacientes.isEmpty()) {
                    listaNombresPacientes.add(getString(R.string.medico_sin_pacientes));
                }

                adaptadorSpinner.notifyDataSetChanged();

                if (!listaUidsPacientes.isEmpty()) {
                    escucharDatosPaciente(listaUidsPacientes.get(0));
                }
            }

            @Override
            public void onError(@NonNull String mensaje) {
                if (!isAdded() || getView() == null) return;
                listaNombresPacientes.clear();
                listaNombresPacientes.add(getString(R.string.medico_sin_pacientes));
                adaptadorSpinner.notifyDataSetChanged();
            }
        });
    }

    private void escucharDatosPaciente(@NonNull String uidPaciente) {
        monitorizacionController.escucharPaciente(uidPaciente, new MonitorizacionController.LecturaCallback() {
            @Override
            public void onLecturaActualizada(@Nullable LecturaPaciente lectura) {
                if (!isAdded() || getView() == null) return;

                if (lectura == null) {
                    mostrarSinDatos();
                    return;
                }

                bpmTextView.setText(lectura.getBpm() > 0
                        ? String.valueOf(lectura.getBpm())
                        : "--");
                posturaTextView.setText((lectura.getBpm() > 0 || lectura.getAnguloPostura() > 0)
                        ? lectura.getAnguloPostura() + "°"
                        : "--");
                movimientoTextView.setText(lectura.getMovimiento() != null && !lectura.getMovimiento().isEmpty()
                        ? lectura.getMovimiento()
                        : "--");

                actualizarBannerEstado(lectura.isEnAlerta());

                if (lectura.tieneUbicacionValida()) {
                    ultimaCoordenadaPaciente = new LatLng(lectura.getLatitud(), lectura.getLongitud());
                    coordenadasTextView.setText(String.format(Locale.getDefault(),
                            "Lat: %.5f · Lon: %.5f", lectura.getLatitud(), lectura.getLongitud()));
                    String tituloMarcador = lectura.getPacienteNombre() != null
                            ? lectura.getPacienteNombre()
                            : "Paciente";
                    actualizarMarcadorMapa(ultimaCoordenadaPaciente, tituloMarcador);
                } else {
                    ultimaCoordenadaPaciente = null;
                    coordenadasTextView.setText(R.string.medico_sin_gps);
                    if (mapa != null) {
                        mapa.clear();
                        marcadorPaciente = null;
                    }
                }
            }

            @Override
            public void onError(@NonNull String mensaje) {
                // Mantiene los últimos datos mostrados ante error de conexión
            }
        });
    }

    private void iniciarEscuchaAlertasGlobales() {
        monitorizacionController.escucharAlertasGlobales(lectura -> {
            if (!isAdded() || getContext() == null) return;

            String nombre = lectura.getPacienteNombre() != null
                    ? lectura.getPacienteNombre()
                    : "Paciente";

            // 1. Lanzar notificación nativa en el teléfono del médico
            String titulo = "¡Alerta! " + nombre;
            String cuerpo = String.format(Locale.getDefault(),
                    "Pulso: %d BPM · Postura: %d° · Sin movimiento",
                    lectura.getBpm(),
                    lectura.getAnguloPostura());
            ServicioMensajeriaFirebase.mostrarNotificacion(requireContext(), titulo, cuerpo);

            // 2. Seleccionar automáticamente ese paciente en el Spinner
            int indice = listaUidsPacientes.indexOf(lectura.getPacienteId());
            if (indice >= 0) {
                spinnerPacientes.setSelection(indice);
            }
        });
    }

    private void actualizarMarcadorMapa(LatLng coordenada, String titulo) {
        if (mapa == null) return;

        if (marcadorPaciente == null) {
            marcadorPaciente = mapa.addMarker(new MarkerOptions()
                    .position(coordenada)
                    .title(titulo));
        } else {
            marcadorPaciente.setPosition(coordenada);
            marcadorPaciente.setTitle(titulo);
        }
        mapa.animateCamera(CameraUpdateFactory.newLatLngZoom(coordenada, 16f));
    }

    private void actualizarBannerEstado(boolean enAlerta) {
        if (enAlerta) {
            estadoContainer.setBackgroundColor(Color.parseColor("#C62828"));
            estadoIcono.setImageResource(R.drawable.ic_alerta);
            estadoIcono.setColorFilter(Color.WHITE);
            estadoTitulo.setText(R.string.medico_estado_alerta_titulo);
            estadoTitulo.setTextColor(Color.WHITE);
            estadoDesc.setText(R.string.medico_estado_alerta_desc);
            estadoDesc.setTextColor(Color.WHITE);

            badgeEstado.setText(R.string.medico_badge_alerta);
            badgeEstado.setBackgroundColor(Color.parseColor("#C62828"));
            badgeEstado.setTextColor(Color.WHITE);
        } else {
            int oscuro = Color.parseColor("#191E1B");
            estadoContainer.setBackgroundColor(Color.parseColor("#D4EC78"));
            estadoIcono.setImageResource(R.drawable.ic_check);
            estadoIcono.setColorFilter(oscuro);
            estadoTitulo.setText(R.string.medico_estado_ok_titulo);
            estadoTitulo.setTextColor(oscuro);
            estadoDesc.setText(R.string.medico_estado_ok_desc);
            estadoDesc.setTextColor(oscuro);

            badgeEstado.setText(R.string.medico_badge_ok);
            badgeEstado.setBackgroundColor(Color.parseColor("#D4EC78"));
            badgeEstado.setTextColor(oscuro);
        }
    }

    private void mostrarSinDatos() {
        actualizarBannerEstado(false);
        estadoDesc.setText(R.string.medico_sin_datos);
        bpmTextView.setText("--");
        posturaTextView.setText("--");
        movimientoTextView.setText("--");
        coordenadasTextView.setText(R.string.medico_sin_gps);
        ultimaCoordenadaPaciente = null;
        if (mapa != null) {
            mapa.clear();
            marcadorPaciente = null;
        }
    }

    @Override
    public void onDestroyView() {
        if (monitorizacionController != null) {
            monitorizacionController.detenerTodosLosListeners();
        }
        super.onDestroyView();
    }
}
