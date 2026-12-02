package com.heartfailure;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;


public class MainActivity extends AppCompatActivity {
    private final Fragment inicioFragment = new HomeFragment();
    private final Fragment parametrosFragment = new ParametrosFragment();
    private final Fragment localizacionFragment = new LocalizacionFragment();
    private Fragment fragmentActivo = inicioFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        FragmentManager fm = getSupportFragmentManager();

        // Adiciona os 3 fragmentos e deixa apenas o Inicio visível ao abrir
        if (savedInstanceState == null) {
            fm.beginTransaction()
                    .add(R.id.contenedor_fragmentos, localizacionFragment, "3").hide(localizacionFragment)
                    .add(R.id.contenedor_fragmentos, parametrosFragment, "2").hide(parametrosFragment)
                    .add(R.id.contenedor_fragmentos, inicioFragment, "1")
                    .commit();
        }

        // Controla a troca de telas ao clicar no menu inferior
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Fragment destino = null;

            if (id == R.id.menu_inicio) {
                destino = inicioFragment;
            } else if (id == R.id.menu_parametros) {
                destino = parametrosFragment;
            } else if (id == R.id.menu_localizacion) {
                destino = localizacionFragment;
            }

            if (destino != null && destino != fragmentActivo) {
                fm.beginTransaction()
                        .hide(fragmentActivo)
                        .show(destino)
                        .commit();
                fragmentActivo = destino;
                return true;
            }
            return destino == fragmentActivo;
        });
    }
}