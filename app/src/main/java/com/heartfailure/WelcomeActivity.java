package com.heartfailure;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;

public class WelcomeActivity extends AppCompatActivity {
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        auth = FirebaseAuth.getInstance();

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
            if (auth.getCurrentUser() != null) {
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            }
        } catch (Exception e){
            Toast.makeText(this, e.toString(), Toast.LENGTH_LONG).show();
        }

    }
    private void abrirRegistro(String rolSeleccionado) {
        Intent intent = new Intent(WelcomeActivity.this, SignInActivity.class);
        intent.putExtra("rol", rolSeleccionado);
        startActivity(intent);
    }

}