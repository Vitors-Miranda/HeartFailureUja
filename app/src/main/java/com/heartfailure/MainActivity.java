package com.heartfailure;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {
    private final Fragment inicioFragment = new HomeFragment();
    private final Fragment parametrosFragment = new ParametrosFragment();
    private final Fragment localizacionFragment = new LocalizacionFragment();
    private final Fragment medicoFragment = new MedicoFragment();

    private Fragment fragmentActivo;
    private boolean esMedico = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigation);
        String rolIntent = getIntent().getStringExtra("rol");

        if (rolIntent != null && !rolIntent.isEmpty()) {
            iniciarInterfazSegunRol(bottomNav, rolIntent, savedInstanceState);
        } else {
            // Si entró directo con sesión guardada, consulta el rol en Firestore
            FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
            if (usuario != null) {
                FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(usuario.getUid())
                        .get()
                        .addOnSuccessListener(doc -> {
                            String rol = doc.exists() ? doc.getString("rol") : "paciente";
                            iniciarInterfazSegunRol(bottomNav, rol != null ? rol : "paciente", savedInstanceState);
                        })
                        .addOnFailureListener(e ->
                                iniciarInterfazSegunRol(bottomNav, "paciente", savedInstanceState));
            } else {
                iniciarInterfazSegunRol(bottomNav, "paciente", savedInstanceState);
            }
        }
    }

    private void iniciarInterfazSegunRol(BottomNavigationView bottomNav, String rol, Bundle savedInstanceState) {
        esMedico = "medico".equalsIgnoreCase(rol);
        FragmentManager fm = getSupportFragmentManager();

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

            fragmentActivo = medicoFragment;
            if (savedInstanceState == null) {
                fm.beginTransaction()
                        .add(R.id.contenedor_fragmentos, inicioFragment, "1").hide(inicioFragment)
                        .add(R.id.contenedor_fragmentos, medicoFragment, "2")
                        .commit();
            }
            bottomNav.setSelectedItemId(R.id.menu_parametros);
        } else {
            fragmentActivo = inicioFragment;
            if (savedInstanceState == null) {
                fm.beginTransaction()
                        .add(R.id.contenedor_fragmentos, localizacionFragment, "3").hide(localizacionFragment)
                        .add(R.id.contenedor_fragmentos, parametrosFragment, "2").hide(parametrosFragment)
                        .add(R.id.contenedor_fragmentos, inicioFragment, "1")
                        .commit();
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