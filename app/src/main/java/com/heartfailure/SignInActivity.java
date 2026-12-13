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

import com.heartfailure.controller.AuthController;
import com.heartfailure.model.Usuario;

/**
 * Vista de registro de nuevos usuarios (paciente o médico).
 */
public class SignInActivity extends AppCompatActivity {
    private static final int PETICION_NOTIFICACIONES = 101;

    private AuthController authController;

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

        authController = new AuthController(this);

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

        authController.registrarUsuario(nombre, email, password, rolSeleccionado,
                new AuthController.AuthCallback() {
                    @Override
                    public void onExito(@NonNull Usuario usuario) {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(SignInActivity.this, "Cuenta creada correctamente",
                                Toast.LENGTH_SHORT).show();
                        verificarPermisosYContinuar(usuario.esMedico());
                    }

                    @Override
                    public void onError(@NonNull String mensaje) {
                        if (isFinishing() || isDestroyed()) return;
                        registrarButton.setEnabled(true);
                        Toast.makeText(SignInActivity.this, mensaje, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void verificarPermisosYContinuar(boolean esMedico) {
        if (esMedico && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    PETICION_NOTIFICACIONES
            );
            return;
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
