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

import com.heartfailure.controller.AuthController;
import com.heartfailure.model.Usuario;

/**
 * Vista de inicio de sesión y recuperación de contraseña.
 */
public class LogInActivity extends AppCompatActivity {
    private static final int PETICION_NOTIFICACIONES = 101;

    private AuthController authController;

    private EditText emailInput;
    private EditText passwordInput;
    private Button accederButton;
    private Button recuperarButton;
    private Button volverWelcomeButton;
    private String rolActual = "paciente";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_log_in);

        authController = new AuthController(this);

        emailInput = findViewById(R.id.emailEditText);
        passwordInput = findViewById(R.id.passwordEditText);
        accederButton = findViewById(R.id.accederButton);
        recuperarButton = findViewById(R.id.recuperarButton);
        volverWelcomeButton = findViewById(R.id.volverWelcomeButton);

        accederButton.setOnClickListener(view -> iniciarSesion());
        recuperarButton.setOnClickListener(view -> recuperarContrasena());
        volverWelcomeButton.setOnClickListener(view -> volverAWelcome());
    }

    private void volverAWelcome() {
        Intent intent = new Intent(LogInActivity.this, WelcomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void iniciarSesion() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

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

        authController.iniciarSesion(email, password, new AuthController.AuthCallback() {
            @Override
            public void onExito(@NonNull Usuario usuario) {
                if (isFinishing() || isDestroyed()) return;
                rolActual = usuario.getRol() != null && !usuario.getRol().isEmpty()
                        ? usuario.getRol()
                        : "paciente";
                verificarPermisosYContinuar(usuario.esMedico());
            }

            @Override
            public void onError(@NonNull String mensaje) {
                if (isFinishing() || isDestroyed()) return;
                accederButton.setEnabled(true);
                Toast.makeText(LogInActivity.this, mensaje, Toast.LENGTH_SHORT).show();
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

        abrirMainActivity();
    }

    @Override
    public void onRequestPermissionsResult(int codigoSolicitud, @NonNull String[] permisos,
                                           @NonNull int[] resultadosPermisos) {
        super.onRequestPermissionsResult(codigoSolicitud, permisos, resultadosPermisos);
        if (codigoSolicitud == PETICION_NOTIFICACIONES) {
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

        authController.recuperarContrasena(email, new AuthController.OperacionCallback() {
            @Override
            public void onExito(@NonNull String mensaje) {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(LogInActivity.this, mensaje, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(@NonNull String mensaje) {
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(LogInActivity.this, mensaje, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void abrirMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("rol", rolActual);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
