package com.puc.toque_no_alvo;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Random;

public class PartidaActivity extends TelaActivity {
    static final String JOGADOR = "jogador";

    private static final int DURACAO_SEGUNDOS = 30;
    private static final int DURACAO_MILLIS = DURACAO_SEGUNDOS * 1000;
    private static final int ALERTA_SEGUNDOS = 5;
    private static final int PONTOS_POR_ACERTO = 10;
    private static final int[] IDS_ALVOS = {
            R.id.alvo_1, R.id.alvo_2, R.id.alvo_3,
            R.id.alvo_4, R.id.alvo_5, R.id.alvo_6,
            R.id.alvo_7, R.id.alvo_8, R.id.alvo_9
    };

    private final Random sorteio = new Random();
    private final ImageButton[] casas = new ImageButton[IDS_ALVOS.length];
    private final Handler interfaceUsuario = new Handler(Looper.getMainLooper());
    private final Runnable limparErro = this::limparCasaErrada;
    private ImageButton casaErrada;

    private String jogador;
    private TextView pontos;
    private TextView tempo;
    private TextView textoErros;
    private LinearProgressIndicator barraTempo;
    private CountDownTimer relogio;
    private long fim;
    private int pontuacao;
    private int erros;
    private int alvo;
    private boolean encerrada;
    private boolean novoRecorde;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        abrirLayout(R.layout.activity_partida);

        jogador = getIntent().getStringExtra(JOGADOR);
        pontos = findViewById(R.id.pontuacao);
        tempo = findViewById(R.id.tempo);
        textoErros = findViewById(R.id.erros);
        barraTempo = findViewById(R.id.barra_tempo);
        barraTempo.setMax(DURACAO_MILLIS);
        ((TextView) findViewById(R.id.nome_jogador)).setText(jogador);
        findViewById(R.id.sair_partida).setOnClickListener(view -> finish());

        for (int i = 0; i < casas.length; i++) {
            int posicao = i;
            casas[i] = findViewById(IDS_ALVOS[i]);
            casas[i].setOnClickListener(view -> tocar(posicao));
        }

        if (estado == null) {
            prepararPartida();
            atualizarTempo(DURACAO_MILLIS);
            return;
        }

        fim = estado.getLong("fim");
        pontuacao = estado.getInt("pontuacao");
        erros = estado.getInt("erros");
        alvo = estado.getInt("alvo");
        encerrada = estado.getBoolean("encerrada");
        novoRecorde = estado.getBoolean("novoRecorde");
        atualizarPlacar();
        atualizarCasas();

        if (encerrada) {
            atualizarTempo(0);
            mostrarResultado();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!encerrada) {
            iniciarRelogio();
        }
    }

    private void prepararPartida() {
        fim = SystemClock.elapsedRealtime() + DURACAO_MILLIS;
        pontuacao = 0;
        erros = 0;
        alvo = sorteio.nextInt(casas.length);
        encerrada = false;
        novoRecorde = false;
        atualizarPlacar();
        atualizarCasas();
    }

    private void iniciarRelogio() {
        long restante = Math.max(0, fim - SystemClock.elapsedRealtime());
        atualizarTempo(restante);
        relogio = new CountDownTimer(restante, 100) {
            @Override
            public void onTick(long millisUntilFinished) {
                atualizarTempo(millisUntilFinished);
            }

            @Override
            public void onFinish() {
                encerrar();
            }
        };
        relogio.start();
    }

    private void tocar(int posicao) {
        if (encerrada) {
            return;
        }
        if (SystemClock.elapsedRealtime() >= fim) {
            encerrar();
            return;
        }

        limparCasaErrada();
        if (posicao == alvo) {
            pontuacao += PONTOS_POR_ACERTO;
            animarAcerto(casas[posicao]);
            alvo = (alvo + 1 + sorteio.nextInt(casas.length - 1)) % casas.length;
            atualizarPlacar();
            atualizarCasas();
        } else {
            erros++;
            atualizarPlacar();
            casaErrada = casas[posicao];
            casaErrada.setActivated(true);
            casaErrada.performHapticFeedback(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? HapticFeedbackConstants.REJECT : HapticFeedbackConstants.VIRTUAL_KEY);
            interfaceUsuario.postDelayed(limparErro, 240);
        }
    }

    /** Pequeno "pulo" na casa acertada. */
    private void animarAcerto(View casa) {
        casa.animate().cancel();
        casa.setScaleX(0.85f);
        casa.setScaleY(0.85f);
        casa.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
    }

    private void limparCasaErrada() {
        interfaceUsuario.removeCallbacks(limparErro);
        if (casaErrada != null) {
            casaErrada.setActivated(false);
            casaErrada = null;
        }
    }

    private void atualizarCasas() {
        for (int i = 0; i < casas.length; i++) {
            boolean selecionada = !encerrada && i == alvo;
            casas[i].setSelected(selecionada);
            casas[i].setEnabled(!encerrada);
            casas[i].setContentDescription(getString(
                    selecionada ? R.string.casa_alvo : R.string.casa, i + 1));
        }
    }

    private void atualizarPlacar() {
        pontos.setText(getString(R.string.numero, pontuacao));
        textoErros.setText(getString(R.string.numero, erros));
    }

    private void atualizarTempo(long millis) {
        long segundos = (millis + 999) / 1000;
        tempo.setText(getString(R.string.segundos, segundos));

        // Nos últimos segundos o relógio e a barra ficam vermelhos.
        int cor = ContextCompat.getColor(this,
                segundos <= ALERTA_SEGUNDOS ? R.color.erro : R.color.acento);
        tempo.setTextColor(cor);
        barraTempo.setIndicatorColor(cor);
        barraTempo.setProgressCompat((int) Math.min(millis, DURACAO_MILLIS), false);
    }

    private void encerrar() {
        if (encerrada) {
            return;
        }
        encerrada = true;
        relogio.cancel();
        limparCasaErrada();
        atualizarTempo(0);
        atualizarCasas();

        SharedPreferences preferencias = getSharedPreferences(MainActivity.PREFERENCIAS, MODE_PRIVATE);
        novoRecorde = pontuacao > preferencias.getInt(MainActivity.RECORDE, 0);
        SharedPreferences.Editor edicao = preferencias.edit().putInt(MainActivity.TOTAL_PARTIDAS,
                preferencias.getInt(MainActivity.TOTAL_PARTIDAS, 0) + 1);
        if (novoRecorde) {
            edicao.putInt(MainActivity.RECORDE, pontuacao);
        }
        edicao.apply();

        Context contexto = getApplicationContext();
        Instant data = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        PartidasApi.registrar(jogador, data, pontuacao, DURACAO_SEGUNDOS, novoRecorde,
                () -> Toast.makeText(contexto, R.string.falha_envio, Toast.LENGTH_LONG).show());
        mostrarResultado();
    }

    private void mostrarResultado() {
        int acertos = pontuacao / PONTOS_POR_ACERTO;
        int toques = acertos + erros;
        int precisao = toques == 0 ? 0 : Math.round(acertos * 100f / toques);
        String mensagem = getResources().getQuantityString(
                R.plurals.pontuacao_final, pontuacao, pontuacao)
                + "\n\n" + getString(R.string.estatisticas, acertos, erros, precisao);

        new AlertDialog.Builder(this)
                .setTitle(novoRecorde ? R.string.novo_recorde : R.string.partida_encerrada)
                .setMessage(mensagem)
                .setPositiveButton(R.string.jogar_novamente, (dialogo, botao) -> {
                    prepararPartida();
                    iniciarRelogio();
                })
                .setNegativeButton(R.string.voltar_inicio, (dialogo, botao) -> finish())
                .setCancelable(false)
                .show();
    }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putLong("fim", fim);
        estado.putInt("pontuacao", pontuacao);
        estado.putInt("erros", erros);
        estado.putInt("alvo", alvo);
        estado.putBoolean("encerrada", encerrada);
        estado.putBoolean("novoRecorde", novoRecorde);
    }

    @Override
    protected void onStop() {
        if (relogio != null) {
            relogio.cancel();
        }
        limparCasaErrada();
        super.onStop();
    }
}
