package com.example.cacadordecores.rede;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.cacadordecores.dados.Jogada;
import com.example.cacadordecores.dados.Preferencias;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Comunicacao com o WebService do professor (PHP + MySQL), sempre em JSON.
 *
 * POST api/jogadas.php  -> cadastra a partida
 * GET  api/jogadas.php?grupo=...&limite=... -> lista as partidas (mais recentes primeiro)
 *
 * As chamadas rodam numa thread separada (a rede nao pode rodar na thread principal)
 * e o resultado volta pra thread da interface pelo Handler.
 */
public class WebServiceClient {

    public static final String TAG = "WebService";
    public static final String URL_API = "https://ferdinandizdoom.com/trabalho_final/api/jogadas.php";
    /** Identifica as partidas deste jogo no banco compartilhado. */
    public static final String GRUPO = "cacador-de-cores";

    private static final int TIMEOUT_MS = 8000;

    private static final ExecutorService executor = Executors.newFixedThreadPool(2);
    private static final Handler handlerPrincipal = new Handler(Looper.getMainLooper());

    public interface Callback<T> {
        void onSucesso(T resultado);

        void onErro(String mensagem);
    }

    public interface PendentesListener {
        void onTerminou(int enviadas);
    }

    // =============== POST ===============

    public static void enviarJogada(final Jogada jogada, final Callback<Void> callback) {
        executor.execute(() -> {
            try {
                postSincrono(jogada);
                handlerPrincipal.post(() -> callback.onSucesso(null));
            } catch (Exception e) {
                Log.e(TAG, "Falha no POST: " + e.getMessage());
                handlerPrincipal.post(() -> callback.onErro(e.getMessage()));
            }
        });
    }

    /**
     * Tenta mandar as partidas que ficaram guardadas quando nao tinha internet.
     * Retorna (no callback) quantas foram enviadas.
     */
    public static void enviarPendentes(final Preferencias prefs, final PendentesListener listener) {
        executor.execute(() -> {
            List<Jogada> pendentes = prefs.retirarPendentes();
            int enviadas = 0;
            for (Jogada j : pendentes) {
                try {
                    postSincrono(j);
                    enviadas++;
                } catch (Exception e) {
                    // continua sem rede, devolve pra fila
                    prefs.adicionarPendente(j);
                }
            }
            final int total = enviadas;
            handlerPrincipal.post(() -> listener.onTerminou(total));
        });
    }

    private static void postSincrono(Jogada jogada) throws Exception {
        String corpo = jogada.toJson().toString();
        Log.d(TAG, "POST " + URL_API);
        Log.d(TAG, "  enviando JSON: " + corpo);

        HttpURLConnection con = (HttpURLConnection) new URL(URL_API).openConnection();
        try {
            con.setRequestMethod("POST");
            con.setConnectTimeout(TIMEOUT_MS);
            con.setReadTimeout(TIMEOUT_MS);
            con.setDoOutput(true);
            con.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            con.setRequestProperty("Accept", "application/json");

            OutputStream os = con.getOutputStream();
            os.write(corpo.getBytes(StandardCharsets.UTF_8));
            os.close();

            int codigo = con.getResponseCode();
            String resposta = lerResposta(con, codigo);
            Log.d(TAG, "  resposta HTTP " + codigo + ": " + resposta);

            if (codigo < 200 || codigo >= 300) {
                throw new Exception("HTTP " + codigo);
            }
            JSONObject json = new JSONObject(resposta);
            if (!json.optBoolean("sucesso", true)) {
                throw new Exception(json.optString("mensagem", "servidor recusou a partida"));
            }
        } finally {
            con.disconnect();
        }
    }

    // =============== GET ===============

    /** As 10 partidas mais recentes deste jogo. */
    public static void buscarRecentes(final Callback<List<Jogada>> callback) {
        executor.execute(() -> {
            try {
                List<Jogada> lista = getSincrono(10);
                handlerPrincipal.post(() -> callback.onSucesso(lista));
            } catch (Exception e) {
                Log.e(TAG, "Falha no GET: " + e.getMessage());
                handlerPrincipal.post(() -> callback.onErro(e.getMessage()));
            }
        });
    }

    /** Top 10 por pontuacao. O servidor so ordena por data, entao a ordenacao e feita aqui. */
    public static void buscarRanking(final Callback<List<Jogada>> callback) {
        executor.execute(() -> {
            try {
                List<Jogada> todas = getSincrono(500);
                Collections.sort(todas, (a, b) -> {
                    if (b.getPontuacao() != a.getPontuacao()) {
                        return Integer.compare(b.getPontuacao(), a.getPontuacao());
                    }
                    // empate: quem fez em menos tempo fica na frente
                    return Integer.compare(a.getDuracao(), b.getDuracao());
                });
                List<Jogada> top10 = new ArrayList<>(todas.subList(0, Math.min(10, todas.size())));
                handlerPrincipal.post(() -> callback.onSucesso(top10));
            } catch (Exception e) {
                Log.e(TAG, "Falha no GET: " + e.getMessage());
                handlerPrincipal.post(() -> callback.onErro(e.getMessage()));
            }
        });
    }

    private static List<Jogada> getSincrono(int limite) throws Exception {
        String endereco = URL_API + "?grupo=" + URLEncoder.encode(GRUPO, "UTF-8") + "&limite=" + limite;
        Log.d(TAG, "GET " + endereco);

        HttpURLConnection con = (HttpURLConnection) new URL(endereco).openConnection();
        try {
            con.setRequestMethod("GET");
            con.setConnectTimeout(TIMEOUT_MS);
            con.setReadTimeout(TIMEOUT_MS);
            con.setRequestProperty("Accept", "application/json");

            int codigo = con.getResponseCode();
            String resposta = lerResposta(con, codigo);
            Log.d(TAG, "  resposta HTTP " + codigo + ": " + resposta);

            if (codigo != HttpURLConnection.HTTP_OK) {
                throw new Exception("HTTP " + codigo);
            }

            JSONObject json = new JSONObject(resposta);
            if (!json.optBoolean("sucesso", false)) {
                throw new Exception("servidor respondeu sucesso=false");
            }
            JSONArray array = json.optJSONArray("jogadas");
            List<Jogada> lista = new ArrayList<>();
            if (array != null) {
                for (int i = 0; i < array.length(); i++) {
                    lista.add(Jogada.fromJson(array.getJSONObject(i)));
                }
            }
            return lista;
        } finally {
            con.disconnect();
        }
    }

    private static String lerResposta(HttpURLConnection con, int codigo) throws Exception {
        InputStream in = codigo >= 400 ? con.getErrorStream() : con.getInputStream();
        if (in == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        String linha;
        while ((linha = reader.readLine()) != null) {
            sb.append(linha);
        }
        reader.close();
        return sb.toString();
    }
}
