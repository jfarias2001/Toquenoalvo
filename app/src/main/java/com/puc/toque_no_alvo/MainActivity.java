package com.puc.toque_no_alvo;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.os.BundleCompat;

public class MainActivity extends TelaActivity {
    static final String PREFERENCIAS = "jogo";
    static final String RECORDE = "recorde";
    static final String TOTAL_PARTIDAS = "total_partidas";
    static final String ULTIMO_APELIDO = "ultimo_apelido";

    private EditText apelido;
    private TextView recorde;
    private TextView totalPartidas;
    private Intent destinoPendente;
    private boolean solicitouRede;
    private final ActivityResultLauncher<String> permissaoRede = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), concedida -> {
                if (destinoPendente != null) {
                    Intent destino = destinoPendente;
                    destinoPendente = null;
                    startActivity(destino);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        abrirLayout(R.layout.activity_main);

        if (savedInstanceState != null) {
            destinoPendente = BundleCompat.getParcelable(savedInstanceState, "destino", Intent.class);
            solicitouRede = savedInstanceState.getBoolean("solicitouRede");
        }

        apelido = findViewById(R.id.apelido);
        recorde = findViewById(R.id.recorde);
        totalPartidas = findViewById(R.id.total_partidas);

        // Preenche com o último apelido usado (somente na primeira abertura da tela).
        if (savedInstanceState == null) {
            apelido.setText(preferencias().getString(ULTIMO_APELIDO, ""));
        }
        apelido.setOnEditorActionListener((campo, acao, evento) -> {
            if (acao == EditorInfo.IME_ACTION_GO) {
                jogar();
                return true;
            }
            return false;
        });

        findViewById(R.id.jogar).setOnClickListener(view -> jogar());
        findViewById(R.id.historico).setOnClickListener(view ->
                abrirTela(new Intent(this, HistoricoActivity.class)));
        findViewById(R.id.como_jogar).setOnClickListener(view -> mostrarRegras());
    }

    @Override
    protected void onResume() {
        super.onResume();
        SharedPreferences preferencias = preferencias();
        recorde.setText(getString(R.string.pontos, preferencias.getInt(RECORDE, 0)));
        totalPartidas.setText(getString(R.string.numero, preferencias.getInt(TOTAL_PARTIDAS, 0)));
    }

    private SharedPreferences preferencias() {
        return getSharedPreferences(PREFERENCIAS, MODE_PRIVATE);
    }

    private void mostrarRegras() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.como_jogar_titulo)
                .setMessage(R.string.regras)
                .setPositiveButton(R.string.entendi, null)
                .show();
    }

    private void jogar() {
        String jogador = apelido.getText().toString().trim();
        if (jogador.isEmpty()) {
            apelido.setError(getString(R.string.apelido_obrigatorio));
            apelido.requestFocus();
            return;
        }

        preferencias().edit().putString(ULTIMO_APELIDO, jogador).apply();
        Intent intent = new Intent(this, PartidaActivity.class);
        intent.putExtra(PartidaActivity.JOGADOR, jogador);
        abrirTela(intent);
    }

    private void abrirTela(Intent destino) {
        String servidor = Uri.parse(BuildConfig.PARTIDAS_URL).getHost();
        if (!solicitouRede && "10.0.2.2".equals(servidor)
                && Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN
                && checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK)
                != PackageManager.PERMISSION_GRANTED) {
            destinoPendente = destino;
            solicitouRede = true;
            permissaoRede.launch(Manifest.permission.ACCESS_LOCAL_NETWORK);
        } else {
            startActivity(destino);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putParcelable("destino", destinoPendente);
        estado.putBoolean("solicitouRede", solicitouRede);
    }
}
