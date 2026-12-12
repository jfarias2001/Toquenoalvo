package com.puc.toque_no_alvo;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

final class HistoricoAdapter extends RecyclerView.Adapter<HistoricoAdapter.Linha> {
    private final DateTimeFormatter formatoData = DateTimeFormatter
            .ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());
    private List<Partida> partidas = Collections.emptyList();
    private List<Partida> destaques = Collections.emptyList();

    void exibir(List<Partida> partidas) {
        this.partidas = partidas;
        List<Partida> porPontuacao = new ArrayList<>(partidas);
        porPontuacao.sort(Comparator.comparingInt((Partida partida) -> partida.pontuacao)
                .reversed());
        destaques = porPontuacao.subList(0, Math.min(3, porPontuacao.size()));
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Linha onCreateViewHolder(@NonNull ViewGroup pai, int tipo) {
        View item = LayoutInflater.from(pai.getContext()).inflate(R.layout.item_partida, pai, false);
        return new Linha(item);
    }

    @Override
    public void onBindViewHolder(@NonNull Linha linha, int posicao) {
        Partida partida = partidas.get(posicao);
        Context contexto = linha.itemView.getContext();
        linha.jogador.setText(partida.jogador);
        linha.data.setText(formatoData.format(partida.data));
        linha.pontuacao.setText(contexto.getString(R.string.pontos, partida.pontuacao));

        int lugar = destaques.indexOf(partida);
        linha.itemView.setActivated(lugar >= 0);
        linha.colocacao.setVisibility(lugar >= 0 ? View.VISIBLE : View.GONE);
        if (lugar >= 0) {
            linha.colocacao.setText(contexto.getString(R.string.colocacao, lugar + 1));
        }
    }

    @Override
    public int getItemCount() {
        return partidas.size();
    }

    static final class Linha extends RecyclerView.ViewHolder {
        final TextView jogador;
        final TextView data;
        final TextView pontuacao;
        final TextView colocacao;

        Linha(View item) {
            super(item);
            jogador = item.findViewById(R.id.jogador_partida);
            data = item.findViewById(R.id.data_partida);
            pontuacao = item.findViewById(R.id.pontos_partida);
            colocacao = item.findViewById(R.id.colocacao);
        }
    }
}
