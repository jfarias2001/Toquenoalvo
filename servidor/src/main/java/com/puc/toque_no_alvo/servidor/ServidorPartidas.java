package com.puc.toque_no_alvo.servidor;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.concurrent.Executors;

import static java.nio.charset.StandardCharsets.UTF_8;

public final class ServidorPartidas {
    private static final String ROTA = "/partidas";
    private static final int PORTA = 8080;
    private static final int LIMITE_CORPO = 4096;
    private static final DateTimeFormatter FORMATO_DATA = new DateTimeFormatterBuilder()
            .appendInstant(3)
            .toFormatter();

    private final String enderecoBanco;

    private ServidorPartidas(Path banco) {
        enderecoBanco = "jdbc:sqlite:" + banco.toAbsolutePath();
    }

    public static void main(String[] args) throws IOException, SQLException {
        Path banco = Path.of(args.length == 0 ? "partidas.sqlite3" : args[0]);
        ServidorPartidas partidas = new ServidorPartidas(banco);
        partidas.criarTabela();

        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", PORTA), 0);
        servidor.createContext("/", partidas::atender);
        servidor.setExecutor(Executors.newFixedThreadPool(4));
        servidor.start();
        System.out.printf("Serviço de partidas em http://127.0.0.1:%d%s%n", PORTA, ROTA);
    }

    private void criarTabela() throws SQLException {
        try (Connection banco = abrirBanco(); Statement sql = banco.createStatement()) {
            sql.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS partidas (
                        id INTEGER PRIMARY KEY,
                        jogador TEXT NOT NULL,
                        data TEXT NOT NULL,
                        pontuacao INTEGER NOT NULL,
                        duracao INTEGER NOT NULL,
                        novoRecorde INTEGER NOT NULL
                    )
                    """);
        }
    }

    private Connection abrirBanco() throws SQLException {
        return DriverManager.getConnection(enderecoBanco);
    }

    private void atender(HttpExchange troca) throws IOException {
        try {
            if (!ROTA.equals(troca.getRequestURI().getPath())) {
                responder(troca, 404, erro("Rota não encontrada"));
                return;
            }

            switch (troca.getRequestMethod()) {
                case "GET" -> consultar(troca);
                case "POST" -> registrar(troca);
                default -> {
                    troca.getResponseHeaders().set("Allow", "GET, POST");
                    responder(troca, 405, erro("Método não permitido"));
                }
            }
        } catch (SQLException falha) {
            System.err.println(falha.getMessage());
            responder(troca, 500, erro("Não foi possível acessar as partidas"));
        } finally {
            troca.close();
        }
    }

    private void consultar(HttpExchange troca) throws IOException, SQLException {
        String filtro = troca.getRequestURI().getRawQuery();
        String ordem;
        if (filtro == null || filtro.equals("ordem=recentes")) {
            ordem = "data DESC, id DESC";
        } else if (filtro.equals("ordem=pontuacao")) {
            ordem = "pontuacao DESC, data DESC, id DESC";
        } else {
            responder(troca, 400, erro("Ordem inválida"));
            return;
        }

        String consulta = "SELECT jogador, data, pontuacao, duracao, novoRecorde "
                + "FROM partidas ORDER BY " + ordem + " LIMIT 10";
        JSONArray partidas = new JSONArray();
        try (Connection banco = abrirBanco();
             Statement sql = banco.createStatement();
             ResultSet dados = sql.executeQuery(consulta)) {
            while (dados.next()) {
                partidas.put(new JSONObject()
                        .put("jogador", dados.getString("jogador"))
                        .put("data", dados.getString("data"))
                        .put("pontuacao", dados.getInt("pontuacao"))
                        .put("duracao", dados.getInt("duracao"))
                        .put("novoRecorde", dados.getBoolean("novoRecorde")));
            }
        }
        responder(troca, 200, partidas);
    }

    private void registrar(HttpExchange troca) throws IOException, SQLException {
        byte[] corpo = troca.getRequestBody().readNBytes(LIMITE_CORPO + 1);
        if (corpo.length > LIMITE_CORPO) {
            responder(troca, 413, erro("Dados da partida excedem o limite"));
            return;
        }

        Partida partida;
        try {
            partida = lerPartida(new JSONObject(new String(corpo, UTF_8)));
        } catch (JSONException | DateTimeParseException | IllegalArgumentException falha) {
            responder(troca, 400, erro("Dados da partida inválidos"));
            return;
        }

        String insercao = "INSERT INTO partidas (jogador, data, pontuacao, duracao, novoRecorde) "
                + "VALUES (?, ?, ?, ?, ?) RETURNING id";
        long id;
        try (Connection banco = abrirBanco();
             PreparedStatement sql = banco.prepareStatement(insercao)) {
            sql.setString(1, partida.jogador());
            sql.setString(2, partida.data());
            sql.setInt(3, partida.pontuacao());
            sql.setInt(4, partida.duracao());
            sql.setBoolean(5, partida.novoRecorde());
            try (ResultSet resultado = sql.executeQuery()) {
                if (!resultado.next()) {
                    throw new SQLException("O registro da partida não retornou um identificador");
                }
                id = resultado.getLong("id");
            }
        }
        responder(troca, 201, new JSONObject().put("id", id));
    }

    private Partida lerPartida(JSONObject json) {
        String jogador = json.getString("jogador").strip();
        String data = FORMATO_DATA.format(Instant.parse(json.getString("data")));
        Object pontuacao = json.get("pontuacao");
        Object duracao = json.get("duracao");
        Object novoRecorde = json.get("novoRecorde");
        if (jogador.isEmpty() || jogador.codePointCount(0, jogador.length()) > 30
                || !(pontuacao instanceof Integer pontos) || pontos < 0
                || !(duracao instanceof Integer segundos) || segundos <= 0
                || !(novoRecorde instanceof Boolean recorde)) {
            throw new IllegalArgumentException();
        }
        return new Partida(jogador, data, pontos, segundos, recorde);
    }

    private JSONObject erro(String mensagem) {
        return new JSONObject().put("erro", mensagem);
    }

    private void responder(HttpExchange troca, int status, Object dados) throws IOException {
        byte[] corpo = dados.toString().getBytes(UTF_8);
        troca.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        troca.sendResponseHeaders(status, corpo.length);
        try (OutputStream saida = troca.getResponseBody()) {
            saida.write(corpo);
        }
    }

    private record Partida(String jogador, String data, int pontuacao, int duracao, boolean novoRecorde) {
    }
}
