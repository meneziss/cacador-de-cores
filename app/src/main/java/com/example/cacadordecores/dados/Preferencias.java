package com.example.cacadordecores.dados;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Tudo que fica salvo no aparelho via SharedPreferences:
 * o recorde, o nome do jogador e as partidas que nao conseguiram ser enviadas (sem internet).
 */
public class Preferencias {

    private static final String ARQUIVO = "cacador_de_cores";
    private static final String CHAVE_RECORDE = "recorde";
    private static final String CHAVE_JOGADOR = "jogador";
    private static final String CHAVE_PENDENTES = "pendentes";

    private final SharedPreferences prefs;

    public Preferencias(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }

    public int getRecorde() {
        return prefs.getInt(CHAVE_RECORDE, 0);
    }

    public void salvarRecorde(int pontos) {
        prefs.edit().putInt(CHAVE_RECORDE, pontos).apply();
    }

    public String getJogador() {
        return prefs.getString(CHAVE_JOGADOR, "");
    }

    public void salvarJogador(String nome) {
        prefs.edit().putString(CHAVE_JOGADOR, nome).apply();
    }

    // ---------- fila de partidas pendentes (modo offline) ----------

    public synchronized void adicionarPendente(Jogada jogada) {
        try {
            JSONArray array = new JSONArray(prefs.getString(CHAVE_PENDENTES, "[]"));
            array.put(jogada.toJson());
            prefs.edit().putString(CHAVE_PENDENTES, array.toString()).apply();
        } catch (JSONException e) {
            // se o JSON salvo estiver corrompido, recomeca a fila
            prefs.edit().putString(CHAVE_PENDENTES, "[]").apply();
        }
    }

    /** Retira todas as pendentes da fila (quem chamou fica responsavel por devolver as que falharem). */
    public synchronized List<Jogada> retirarPendentes() {
        List<Jogada> lista = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(prefs.getString(CHAVE_PENDENTES, "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                lista.add(Jogada.fromJson(obj));
            }
        } catch (JSONException e) {
            // ignora, devolve o que conseguiu ler
        }
        prefs.edit().putString(CHAVE_PENDENTES, "[]").apply();
        return lista;
    }

    public synchronized int quantidadePendentes() {
        try {
            return new JSONArray(prefs.getString(CHAVE_PENDENTES, "[]")).length();
        } catch (JSONException e) {
            return 0;
        }
    }
}
