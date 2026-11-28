package com.heartfailure;

import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class SignInActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_in);
        TextView perfilBadge = findViewById(R.id.perfilBadgeTextView);

        String rol = getIntent().getStringExtra("rol");
        if (rol == null || rol.isEmpty()) {
            rol = "paciente"; // Valor por defecto seguro
        }

        perfilBadge.setText("PERFIL: " + rol.toUpperCase());
    }
}