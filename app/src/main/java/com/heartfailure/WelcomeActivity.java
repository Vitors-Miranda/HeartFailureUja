package com.heartfailure;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class WelcomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        LinearLayout opcionPaciente = findViewById(R.id.opcionPacienteLayout);
        LinearLayout opcionMedico = findViewById(R.id.opcionMedicoLayout);

        opcionPaciente.setOnClickListener(view -> abrirRegistro("paciente"));
        opcionMedico.setOnClickListener(view -> abrirRegistro("medico"));
    }

    private void abrirRegistro(String rolSeleccionado) {
        Intent intent = new Intent(WelcomeActivity.this, SignInActivity.class);
        intent.putExtra("rol", rolSeleccionado);
        startActivity(intent);
    }
}