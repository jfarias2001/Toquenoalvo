package com.puc.toque_no_alvo;

import java.time.Instant;

final class Partida {
    final String jogador;
    final Instant data;
    final int pontuacao;

    Partida(String jogador, Instant data, int pontuacao) {
        this.jogador = jogador;
        this.data = data;
        this.pontuacao = pontuacao;
    }
}
