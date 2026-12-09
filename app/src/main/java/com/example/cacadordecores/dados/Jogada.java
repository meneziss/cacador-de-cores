package com.example.cacadordecores.dados;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Representa uma partida (jogada) do jogo, do jeito que vai e volta do WebService.
 */
public class Jogada {

    private int id;
    private String jogador;
    private String grupo;
    private String data;      // formato yyyy-MM-dd
    private int pontuacao;
    private int duracao;      // em segundos
    private boolean recorde;

    public Jogada(String jogador, String grupo, String data, int pontuacao, int duracao, boolean recorde) {
        this.jogador = jogador;
        this.grupo = grupo;
        this.data = data;
        this.pontuacao = pontuacao;
        this.duracao = duracao;
        this.recorde = recorde;
    }

    /** Monta o JSON que vai no corpo do POST. */
    public JSONObject toJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("jogador", jogador);
        json.put("grupo", grupo);
        json.put("data", data);
        json.put("pontuacao", pontuacao);
        json.put("duracao", duracao);
        json.put("recorde", recorde);
        return json;
    }

    /** Converte um item do array "jogadas" retornado pelo GET. */
    public static Jogada fromJson(JSONObject json) {
        Jogada j = new Jogada(
                json.optString("jogador", "?"),
                json.optString("grupo", ""),
                json.optString("data", ""),
                json.optInt("pontuacao", 0),
                json.optInt("duracao", 0),
                json.optBoolean("recorde", false));
        j.id = json.optInt("id", 0);
        return j;
    }

    public int getId() {
        return id;
    }

    public String getJogador() {
        return jogador;
    }

    public String getGrupo() {
        return grupo;
    }

    public String getData() {
        return data;
    }

    public int getPontuacao() {
        return pontuacao;
    }

    public int getDuracao() {
        return duracao;
    }

    public boolean isRecorde() {
        return recorde;
    }
}
