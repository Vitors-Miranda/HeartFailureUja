package com.heartfailure;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.heartfailure.controller.AuthController;

/**
 * Vista de bienvenida que redirige a la pantalla principal si existe sesión activa
 * o permite elegir registro (paciente/médico) e inicio de sesión.
 */
public class WelcomeActivity extends AppCompatActivity {
    private AuthController authController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        authController = new AuthController(this);

        LinearLayout opcionPaciente = findViewById(R.id.opcionPacienteLayout);
        LinearLayout opcionMedico = findViewById(R.id.opcionMedicoLayout);
        Button irLoginButton = findViewById(R.id.irLoginButton);

        opcionPaciente.setOnClickListener(view -> abrirRegistro("paciente"));
        opcionMedico.setOnClickListener(view -> abrirRegistro("medico"));
        irLoginButton.setOnClickListener(view -> {
            Intent intent = new Intent(WelcomeActivity.this, LogInActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onStart() {
        try {
            super.onStart();
            if (authController.haySesionActiva()) {
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            }
        } catch (Exception e) {
            Toast.makeText(this, e.toString(), Toast.LENGTH_LONG).show();
        }
    }

    private void abrirRegistro(String rolSeleccionado) {
        Intent intent = new Intent(WelcomeActivity.this, SignInActivity.class);
        intent.putExtra("rol", rolSeleccionado);
        startActivity(intent);
    }
}
