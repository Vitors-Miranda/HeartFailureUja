package com.heartfailure;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.HashMap;
import java.util.Map;

public class SignInActivity extends AppCompatActivity {
    private static final int PETICION_NOTIFICACIONES = 101;

    private FirebaseAuth auth;
    private FirebaseFirestore dbFirestore;
    private DatabaseHelper dbLocal;

    private EditText nombreInput;
    private EditText emailInput;
    private EditText passwordInput;
    private EditText confirmPasswordInput;
    private Button registrarButton;
    private Button irLoginButton;

    private String rolSeleccionado = "paciente";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_in);

        // Firebase y SQLite
        auth = FirebaseAuth.getInstance();
        dbFirestore = FirebaseFirestore.getInstance();
        dbLocal = new DatabaseHelper(this);

        TextView perfilBadge = findViewById(R.id.perfilBadgeTextView);
        String rol = getIntent().getStringExtra("rol");
        if (rol != null && !rol.isEmpty()) {
            rolSeleccionado = rol;
        }

        perfilBadge.setText("PERFIL: " + rolSeleccionado.toUpperCase());

        nombreInput = findViewById(R.id.nombreEditText);
        emailInput = findViewById(R.id.emailEditText);
        passwordInput = findViewById(R.id.passwordEditText);
        confirmPasswordInput = findViewById(R.id.confirmPasswordEditText);
        registrarButton = findViewById(R.id.registrarButton);
        irLoginButton = findViewById(R.id.irLoginButton);

        registrarButton.setOnClickListener(view -> registrarUsuario());
        irLoginButton.setOnClickListener(view -> finish());
    }

    private void registrarUsuario() {
        String nombre = nombreInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        String confirmPassword = confirmPasswordInput.getText().toString();

        if (nombre.isEmpty()) {
            nombreInput.setError("Introduce tu nombre");
            nombreInput.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Correo electrónico no válido");
            emailInput.requestFocus();
            return;
        }

        if (password.length() < 6) {
            passwordInput.setError("La contraseña debe tener al menos 6 caracteres");
            passwordInput.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            confirmPasswordInput.setError("Las contraseñas no coinciden");
            confirmPasswordInput.requestFocus();
            return;
        }

        registrarButton.setEnabled(false);

        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = auth.getCurrentUser();
                        if (user != null) {
                            guardarDatosEnFirestoreYSQLite(user.getUid(), nombre, email);
                        }
                    } else {
                        registrarButton.setEnabled(true);
                        String errorMsg = task.getException() != null
                                ? task.getException().getMessage()
                                : "Error al registrar usuario";
                        Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void guardarDatosEnFirestoreYSQLite(String uid, String nombre, String email) {
        String sensorAsignado = rolSeleccionado.equals("paciente") ? "SV-001" : "";

        Map<String, Object> datosUsuario = new HashMap<>();
        datosUsuario.put("nombre", nombre);
        datosUsuario.put("email", email);
        datosUsuario.put("rol", rolSeleccionado);
        datosUsuario.put("sensor_id", sensorAsignado);

        dbFirestore.collection("users").document(uid)
                .set(datosUsuario)
                .addOnSuccessListener(unused -> {
                    dbLocal.guardarPerfilLocal(uid, nombre, email, rolSeleccionado, sensorAsignado);
                    Toast.makeText(this, "Cuenta creada correctamente", Toast.LENGTH_SHORT).show();
                    configurarRolYContinuar();
                })
                .addOnFailureListener(e -> {
                    registrarButton.setEnabled(true);
                    Toast.makeText(this, "Error al guardar perfil en la nube: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void configurarRolYContinuar() {
        if ("medico".equalsIgnoreCase(rolSeleccionado)) {
            FirebaseMessaging.getInstance().subscribeToTopic("medico_generico");

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        PETICION_NOTIFICACIONES
                );
                return;
            }
        } else {
            FirebaseMessaging.getInstance().unsubscribeFromTopic("medico_generico");
        }

        abrirPantallaPrincipal();
    }

    @Override
    public void onRequestPermissionsResult(int codigoSolicitud, @NonNull String[] permisos,
                                           @NonNull int[] resultadosPermisos) {
        super.onRequestPermissionsResult(codigoSolicitud, permisos, resultadosPermisos);
        if (codigoSolicitud == PETICION_NOTIFICACIONES) {
            abrirPantallaPrincipal();
        }
    }

    private void abrirPantallaPrincipal() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("rol", rolSeleccionado);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}