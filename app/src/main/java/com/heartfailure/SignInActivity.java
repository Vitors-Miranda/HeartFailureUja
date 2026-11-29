package com.heartfailure;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class SignInActivity extends AppCompatActivity {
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
        if (rol == null || rol.isEmpty()) {
            rolSeleccionado = rol;
        }

        perfilBadge.setText("PERFIL: " + rol.toUpperCase());

        nombreInput = findViewById(R.id.nombreEditText);
        emailInput = findViewById(R.id.emailEditText);
        passwordInput = findViewById(R.id.passwordEditText);
        confirmPasswordInput = findViewById(R.id.confirmPasswordEditText);
        registrarButton = findViewById(R.id.registrarButton);
        irLoginButton = findViewById(R.id.irLoginButton);

        registrarButton.setOnClickListener(view -> registrarUsuario());
        irLoginButton.setOnClickListener(view -> finish()); // Volta para a tela anterior

    }

    private void registrarUsuario() {
        String nombre = nombreInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        String confirmPassword = confirmPasswordInput.getText().toString();

        // Validações locais (Sessão 5)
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

        // Desabilita o botão para evitar cliques duplos enquanto a tarefa assíncrona executa
        registrarButton.setEnabled(false);

        // 5. Criar conta no Firebase Authentication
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
        // Sensor padrão pré-atribuído para testes caso seja paciente
        String sensorAsignado = rolSeleccionado.equals("paciente") ? "SV-001" : "";

        Map<String, Object> datosUsuario = new HashMap<>();
        datosUsuario.put("nombre", nombre);
        datosUsuario.put("email", email);
        datosUsuario.put("rol", rolSeleccionado);
        datosUsuario.put("sensor_id", sensorAsignado);

        // 6. Salvar na coleção "users/{uid}" do Cloud Firestore
        dbFirestore.collection("users").document(uid)
                .set(datosUsuario)
                .addOnSuccessListener(unused -> {
                    // 7. Salvar cópia local no SQLite para modo offline
                    dbLocal.guardarPerfilLocal(uid, nombre, email, rolSeleccionado, sensorAsignado);

                    Toast.makeText(this, "Cuenta creada correctamente", Toast.LENGTH_SHORT).show();
                    abrirPantallaPrincipal();
                })
                .addOnFailureListener(e -> {
                    registrarButton.setEnabled(true);
                    Toast.makeText(this, "Error al guardar perfil en la nube: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
    private void abrirPantallaPrincipal() {
        // Redireciona para a HomeActivity (ou Paciente/Medico Activity) limpando a pilha
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}