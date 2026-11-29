package com.heartfailure;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class LogInActivity extends AppCompatActivity {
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

        // 1. Inicializar Firebase e SQLite
        auth = FirebaseAuth.getInstance();
        dbFirestore = FirebaseFirestore.getInstance();
        dbLocal = new DatabaseHelper(this);

        // 2. Vincular componentes do XML
        emailInput = findViewById(R.id.emailEditText);
        passwordInput = findViewById(R.id.passwordEditText);
        accederButton = findViewById(R.id.accederButton);
        recuperarButton = findViewById(R.id.recuperarButton);

        // 3. Configurar eventos de clique
        accederButton.setOnClickListener(view -> iniciarSesion());
        recuperarButton.setOnClickListener(view -> recuperarContrasena());
    }

    private void iniciarSesion() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        // Validações locais (Sessão 5)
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

        // 5. Leer perfil en Cloud Firestore (users/{uid}) y actualizar SQLite
        dbFirestore.collection("users").document(uid).get()
                .addOnSuccessListener(documento -> {
                    if (documento.exists()) {
                        String nombre = documento.getString("nombre");
                        String rol = documento.getString("rol");
                        String sensorId = documento.getString("sensor_id");

                        if (nombre == null) nombre = "Usuario";
                        if (rol == null) rol = "paciente";
                        if (sensorId == null) sensorId = "";

                        dbLocal.guardarPerfilLocal(uid, nombre, email, rol, sensorId);
                    }
                    abrirMainActivity();
                })
                .addOnFailureListener(e -> {
                    // Si falla la red al leer Firestore pero Auth tuvo éxito, entra igual
                    abrirMainActivity();
                });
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
    }
}