package com.heartfailure;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.Locale;

/**
 * Vista de geolocalización en tiempo real del paciente usando Google Maps y GPS.
 */
public class LocalizacionFragment extends Fragment implements OnMapReadyCallback {

    private static final int PETICION_UBICACION = 226;

    private GoogleMap mapa;
    private Marker marcadorActual;
    private LocationManager gestorUbicacion;
    private TextView estado;

    private final LocationListener oyenteUbicacion = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location ubicacion) {
            if (mapa == null || !isAdded()) return;

            LatLng punto = new LatLng(ubicacion.getLatitude(), ubicacion.getLongitude());

            if (marcadorActual == null) {
                marcadorActual = mapa.addMarker(new MarkerOptions()
                        .position(punto)
                        .title("Ubicación actual"));
            } else {
                marcadorActual.setPosition(punto);
            }

            mapa.animateCamera(CameraUpdateFactory.newLatLngZoom(punto, 16f));
            estado.setText(String.format(Locale.getDefault(),
                    "Lat: %.5f | Lon: %.5f (Precisión: %.0f m)",
                    ubicacion.getLatitude(), ubicacion.getLongitude(), ubicacion.getAccuracy()));
        }

        @Override
        public void onProviderDisabled(@NonNull String proveedor) {
            if (isAdded()) {
                estado.setText("GPS desactivado");
            }
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflador, @Nullable ViewGroup contenedor,
                             @Nullable Bundle estadoGuardado) {
        return inflador.inflate(R.layout.fragment_localizacion, contenedor, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle estadoGuardado) {
        super.onViewCreated(vista, estadoGuardado);

        estado = vista.findViewById(R.id.estadoMapa);
        gestorUbicacion = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);

        vista.findViewById(R.id.btnUbicacion).setOnClickListener(v -> verificarPermisoEIniciar());

        // Se usa getChildFragmentManager() porque el mapa está dentro de otro Fragment
        SupportMapFragment fragmentoMapa = (SupportMapFragment)
                getChildFragmentManager().findFragmentById(R.id.mapa);
        if (fragmentoMapa != null) {
            fragmentoMapa.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap mapaGoogle) {
        mapa = mapaGoogle;
        estado.setText("Mapa listo");
        verificarPermisoEIniciar();
    }

    private void verificarPermisoEIniciar() {
        if (!tienePermisoPreciso()) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, PETICION_UBICACION);
        } else if (gestorUbicacion == null) {
            estado.setText("Servicio de ubicación no disponible");
        } else if (!gestorUbicacion.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            estado.setText("Activa el GPS del dispositivo");
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        } else {
            iniciarEscucha();
        }
    }

    private boolean tienePermisoPreciso() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void iniciarEscucha() {
        if (mapa == null || gestorUbicacion == null || !tienePermisoPreciso()) return;
        if (!gestorUbicacion.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            estado.setText("GPS desactivado");
            return;
        }
        try {
            estado.setText("Esperando señal GPS...");
            gestorUbicacion.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER, 1000L, 1.0f, oyenteUbicacion);
        } catch (SecurityException excepcion) {
            estado.setText("Permiso denegado");
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapa != null && tienePermisoPreciso()) {
            iniciarEscucha();
        }
    }

    @Override
    public void onPause() {
        if (gestorUbicacion != null) {
            gestorUbicacion.removeUpdates(oyenteUbicacion);
        }
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int codigoSolicitud, @NonNull String[] permisos,
                                           @NonNull int[] resultadosPermisos) {
        super.onRequestPermissionsResult(codigoSolicitud, permisos, resultadosPermisos);
        if (codigoSolicitud == PETICION_UBICACION) {
            if (tienePermisoPreciso()) {
                iniciarEscucha();
            } else {
                estado.setText("Permiso de ubicación precisa denegado");
            }
        }
    }
}
