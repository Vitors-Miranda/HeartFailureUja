package com.heartfailure;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.heartfailure.controller.AuthController;

/**
 * Actividad principal contenedora de los fragmentos de navegación según el rol del usuario.
 */
public class MainActivity extends AppCompatActivity {
    private static final String TAG_INICIO = "1";
    private static final String TAG_PARAMETROS_O_MEDICO = "2";
    private static final String TAG_LOCALIZACION = "3";

    private Fragment inicioFragment;
    private Fragment parametrosFragment;
    private Fragment localizacionFragment;
    private Fragment medicoFragment;

    private Fragment fragmentActivo;
    private boolean esMedico = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        AuthController authController = new AuthController(this);
        String rolIntent = getIntent().getStringExtra("rol");

        if (rolIntent != null && !rolIntent.isEmpty()) {
            iniciarInterfazSegunRol(bottomNav, rolIntent, savedInstanceState);
        } else {
            authController.obtenerRolUsuarioActual(rol -> {
                if (isFinishing() || isDestroyed()) return;
                iniciarInterfazSegunRol(bottomNav, rol, savedInstanceState);
            });
        }
    }

    private void iniciarInterfazSegunRol(BottomNavigationView bottomNav, String rol,
                                         Bundle savedInstanceState) {
        esMedico = "medico".equalsIgnoreCase(rol);
        FragmentManager fm = getSupportFragmentManager();

        if (savedInstanceState != null) {
            inicioFragment = fm.findFragmentByTag(TAG_INICIO);
            if (esMedico) {
                medicoFragment = fm.findFragmentByTag(TAG_PARAMETROS_O_MEDICO);
            } else {
                parametrosFragment = fm.findFragmentByTag(TAG_PARAMETROS_O_MEDICO);
                localizacionFragment = fm.findFragmentByTag(TAG_LOCALIZACION);
            }
        }

        if (inicioFragment == null) inicioFragment = new HomeFragment();
        if (parametrosFragment == null) parametrosFragment = new ParametrosFragment();
        if (localizacionFragment == null) localizacionFragment = new LocalizacionFragment();
        if (medicoFragment == null) medicoFragment = new MedicoFragment();

        if (esMedico) {
            // Oculta la pestaña de Localización (el mapa ya está dentro de MedicoFragment)
            MenuItem itemLocalizacion = bottomNav.getMenu().findItem(R.id.menu_localizacion);
            if (itemLocalizacion != null) {
                itemLocalizacion.setVisible(false);
            }
            MenuItem itemSeguimiento = bottomNav.getMenu().findItem(R.id.menu_parametros);
            if (itemSeguimiento != null) {
                itemSeguimiento.setTitle("Seguimiento");
            }

            if (savedInstanceState == null) {
                fm.beginTransaction()
                        .add(R.id.contenedor_fragmentos, inicioFragment, TAG_INICIO).hide(inicioFragment)
                        .add(R.id.contenedor_fragmentos, medicoFragment, TAG_PARAMETROS_O_MEDICO)
                        .commitAllowingStateLoss();
                fragmentActivo = medicoFragment;
            } else {
                fragmentActivo = !inicioFragment.isHidden() ? inicioFragment : medicoFragment;
            }
            bottomNav.setSelectedItemId(R.id.menu_parametros);
        } else {
            if (savedInstanceState == null) {
                fm.beginTransaction()
                        .add(R.id.contenedor_fragmentos, localizacionFragment, TAG_LOCALIZACION).hide(localizacionFragment)
                        .add(R.id.contenedor_fragmentos, parametrosFragment, TAG_PARAMETROS_O_MEDICO).hide(parametrosFragment)
                        .add(R.id.contenedor_fragmentos, inicioFragment, TAG_INICIO)
                        .commitAllowingStateLoss();
                fragmentActivo = inicioFragment;
            } else {
                if (!parametrosFragment.isHidden()) {
                    fragmentActivo = parametrosFragment;
                } else if (!localizacionFragment.isHidden()) {
                    fragmentActivo = localizacionFragment;
                } else {
                    fragmentActivo = inicioFragment;
                }
            }
        }

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Fragment destino = null;

            if (id == R.id.menu_inicio) {
                destino = inicioFragment;
            } else if (id == R.id.menu_parametros) {
                destino = esMedico ? medicoFragment : parametrosFragment;
            } else if (id == R.id.menu_localizacion && !esMedico) {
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
