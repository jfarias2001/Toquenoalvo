package com.puc.toque_no_alvo;

import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

abstract class TelaActivity extends AppCompatActivity {
    void abrirLayout(int layout) {
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(layout);
        View raiz = findViewById(R.id.tela);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (view, insets) -> {
            Insets margens = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(margens.left, margens.top, margens.right, margens.bottom);
            return insets;
        });
    }
}
