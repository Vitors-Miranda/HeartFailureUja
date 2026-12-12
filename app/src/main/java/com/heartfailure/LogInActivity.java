package com.heartfailure;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.HashMap;
import java.util.Map;

public class LogInActivity extends AppCompatActivity {
    private static final int PETICION_NOTIFICACIONES = 101;

    private FirebaseAuth auth;
    private FirebaseFirestore dbFirestore;
    private DatabaseHelper dbLocal;

    private EditText emailInput;
    private EditText passwordInput;
    private Button accederButton;
    private Button recuperarButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_log_in);

        // 1. Inicializar Firebase y SQLite
        auth = FirebaseAuth.getInstance();
        dbFirestore = FirebaseFirestore.getInstance();
        dbLocal = new DatabaseHelper(this);

        // 2. Vincular componentes del XML
        emailInput = findViewById(R.id.emailEditText);
        passwordInput = findViewById(R.id.passwordEditText);
        accederButton = findViewById(R.id.accederButton);
        recuperarButton = findViewById(R.id.recuperarButton);

        // 3. Configurar eventos de clic
        accederButton.setOnClickListener(view -> iniciarSesion());
        recuperarButton.setOnClickListener(view -> recuperarContrasena());
    }

    private void iniciarSesion() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        // Validaciones locales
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

        accederButton.setEnabled(false);

        // 4. Autenticar en Firebase Auth
        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = auth.getCurrentUser();
                        if (user != null) {
                            syncPerfil(user);
                        }
                    } else {
                        accederButton.setEnabled(true);
                        Toast.makeText(this, "Error de autenticación. Verifica tus datos.",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void syncPerfil(FirebaseUser user) {
        String uid = user.getUid();
        String email = user.getEmail() != null ? user.getEmail() : "";

        // 5. Leer perfil en Cloud Firestore (users/{uid}), actualizar SQLite y configurar rol 1:1
        dbFirestore.collection("users").document(uid).get()
                .addOnSuccessListener(documento -> {
                    String nombre = "Usuario";
                    String rol = "paciente";
                    String sensorId = "";

                    if (documento.exists()) {
                        if (documento.getString("nombre") != null) {
                            nombre = documento.getString("nombre");
                        }
                        if (documento.getString("rol") != null) {
                            rol = documento.getString("rol");
                        }
                        if (documento.getString("sensor_id") != null) {
                            sensorId = documento.getString("sensor_id");
                        }
                    }

                    dbLocal.guardarPerfilLocal(uid, nombre, email, rol, sensorId);
                    configurarRolEnDispositivo(uid, rol);
                })
                .addOnFailureListener(e -> {
                    // Si falla la red al leer Firestore pero Auth tuvo éxito, entra como paciente por defecto
                    configurarRolEnDispositivo(uid, "paciente");
                });
    }

    private void configurarRolEnDispositivo(String uid, String rolSeleccionado) {
        // 1. Asegurar que el campo "rol" exista en Firestore (users/{uid})
        Map<String, Object> datosRol = new HashMap<>();
        datosRol.put("rol", rolSeleccionado);

        dbFirestore.collection("users")
                .document(uid)
                .set(datosRol, SetOptions.merge());

        // 2. Configurar suscripción 1:1 en Firebase Cloud Messaging
        if ("medico".equalsIgnoreCase(rolSeleccionado)) {
            FirebaseMessaging.getInstance().subscribeToTopic("medico_generico");

            // Pedir permiso de notificaciones en Android 13+ antes de cambiar de pantalla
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

        abrirMainActivity();
    }

    @Override
    public void onRequestPermissionsResult(int codigoSolicitud, @NonNull String[] permisos,
                                           @NonNull int[] resultadosPermisos) {
        super.onRequestPermissionsResult(codigoSolicitud, permisos, resultadosPermisos);
        if (codigoSolicitud == PETICION_NOTIFICACIONES) {
            // Continúa hacia MainActivity tanto si acepta como si rechaza el permiso
            abrirMainActivity();
        }
    }

    private void recuperarContrasena() {
        String email = emailInput.getText().toString().trim();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError("Introduce tu correo para recuperar la contraseña");
            emailInput.requestFocus();
            return;
        }

        auth.sendPasswordResetEmail(email)
                .addOnCompleteListener(this, task -> {
                    String mensaje = task.isSuccessful()
                            ? "Correo de recuperación enviado"
                            : "No se pudo enviar el correo de recuperación";
                    Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show();
                });
    }

    private void abrirMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}