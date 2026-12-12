package com.puc.toque_no_alvo;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class PartidasApi {
    interface Consulta {
        void concluida(List<Partida> partidas);
    }

    /** Filtre por esta tag no Logcat para ver as chamadas HTTP e o JSON trocado. */
    private static final String TAG = "PartidasApi";
    private static final ExecutorService REDE = Executors.newSingleThreadExecutor();
    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());

    private PartidasApi() {
    }

    static void registrar(String jogador, Instant data, int pontuacao, int duracao,
                          boolean novoRecorde, Runnable falha) {
        REDE.execute(() -> {
            HttpURLConnection conexao = null;
            try {
                JSONObject partida = new JSONObject();
                partida.put("jogador", jogador);
                partida.put("data", data.toString());
                partida.put("pontuacao", pontuacao);
                partida.put("duracao", duracao);
                partida.put("novoRecorde", novoRecorde);

                byte[] dados = partida.toString().getBytes(StandardCharsets.UTF_8);
                Log.d(TAG, "POST " + BuildConfig.PARTIDAS_URL + " enviado: " + partida);
                conexao = abrir(BuildConfig.PARTIDAS_URL, "POST");
                conexao.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conexao.setDoOutput(true);
                conexao.setFixedLengthStreamingMode(dados.length);
                try (OutputStream corpo = conexao.getOutputStream()) {
                    corpo.write(dados);
                }
                verificarResposta(conexao);
                Log.d(TAG, "POST resposta " + conexao.getResponseCode() + ": "
                        + lerCorpo(conexao));
            } catch (IOException | JSONException erro) {
                Log.e(TAG, "POST falhou: " + erro);
                PRINCIPAL.post(falha);
            } finally {
                if (conexao != null) {
                    conexao.disconnect();
                }
            }
        });
    }

    static void consultar(boolean top, Consulta sucesso, Runnable falha) {
        REDE.execute(() -> {
            HttpURLConnection conexao = null;
            try {
                String ordem = top ? "pontuacao" : "recentes";
                String endereco = BuildConfig.PARTIDAS_URL + "?ordem=" + ordem;
                Log.d(TAG, "GET " + endereco);
                conexao = abrir(endereco, "GET");
                verificarResposta(conexao);

                String resposta = lerCorpo(conexao);
                Log.d(TAG, "GET resposta " + conexao.getResponseCode() + ": " + resposta);

                JSONArray dados = new JSONArray(resposta);
                List<Partida> partidas = new ArrayList<>();
                for (int i = 0; i < dados.length(); i++) {
                    JSONObject item = dados.getJSONObject(i);
                    partidas.add(new Partida(item.getString("jogador"),
                            Instant.parse(item.getString("data")), item.getInt("pontuacao")));
                }
                PRINCIPAL.post(() -> sucesso.concluida(partidas));
            } catch (IOException | JSONException | DateTimeParseException erro) {
                Log.e(TAG, "GET falhou: " + erro);
                PRINCIPAL.post(falha);
            } finally {
                if (conexao != null) {
                    conexao.disconnect();
                }
            }
        });
    }

    private static HttpURLConnection abrir(String endereco, String metodo) throws IOException {
        HttpURLConnection conexao = (HttpURLConnection) new URL(endereco).openConnection();
        conexao.setRequestMethod(metodo);
        conexao.setConnectTimeout(4000);
        conexao.setReadTimeout(4000);
        conexao.setRequestProperty("Accept", "application/json");
        return conexao;
    }

    private static String lerCorpo(HttpURLConnection conexao) throws IOException {
        StringBuilder resposta = new StringBuilder();
        try (BufferedReader leitor = new BufferedReader(new InputStreamReader(
                conexao.getInputStream(), StandardCharsets.UTF_8))) {
            String linha;
            while ((linha = leitor.readLine()) != null) {
                resposta.append(linha);
            }
        }
        return resposta.toString();
    }

    private static void verificarResposta(HttpURLConnection conexao) throws IOException {
        int status = conexao.getResponseCode();
        if (status < 200 || status >= 300) {
            throw new IOException("HTTP " + status);
        }
    }
}
