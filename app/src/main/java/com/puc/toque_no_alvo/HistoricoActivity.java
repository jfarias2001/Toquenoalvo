package com.puc.toque_no_alvo;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;

public class HistoricoActivity extends TelaActivity {
    private RecyclerView lista;
    private TextView mensagem;
    private HistoricoAdapter adapter;
    private int consultaAtual;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        abrirLayout(R.layout.activity_historico);

        findViewById(R.id.voltar).setOnClickListener(view -> finish());
        lista = findViewById(R.id.partidas);
        mensagem = findViewById(R.id.mensagem_historico);
        adapter = new HistoricoAdapter();
        lista.setLayoutManager(new LinearLayoutManager(this));
        lista.setAdapter(adapter);

        MaterialButtonToggleGroup modos = findViewById(R.id.modos);
        int modo = estado != null ? estado.getInt("modo") : R.id.recentes;
        modos.check(modo);
        carregar(modo == R.id.top);
        modos.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (marcado) {
                carregar(id == R.id.top);
            }
        });
        findViewById(R.id.atualizar).setOnClickListener(view ->
                carregar(modos.getCheckedButtonId() == R.id.top));
    }

    private void carregar(boolean top) {
        int consulta = ++consultaAtual;
        mostrarMensagem(R.string.carregando);
        PartidasApi.consultar(top, partidas -> {
            if (!consultaValida(consulta)) {
                return;
            }
            if (partidas.isEmpty()) {
                mostrarMensagem(R.string.historico_vazio);
                return;
            }

            adapter.exibir(partidas);
            lista.scrollToPosition(0);
            mensagem.setVisibility(View.GONE);
            lista.setVisibility(View.VISIBLE);
        }, () -> {
            if (consultaValida(consulta)) {
                mostrarMensagem(R.string.falha_consulta);
            }
        });
    }

    private boolean consultaValida(int consulta) {
        return consulta == consultaAtual && !isFinishing() && !isDestroyed();
    }

    private void mostrarMensagem(int texto) {
        lista.setVisibility(View.GONE);
        mensagem.setText(texto);
        mensagem.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        MaterialButtonToggleGroup modos = findViewById(R.id.modos);
        estado.putInt("modo", modos.getCheckedButtonId());
    }
}
