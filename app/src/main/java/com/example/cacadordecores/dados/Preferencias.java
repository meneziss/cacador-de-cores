package com.example.cacadordecores.dados;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Tudo que fica salvo no aparelho via SharedPreferences: o recorde e o nome do jogador.
 */
public class Preferencias {

    private static final String ARQUIVO = "cacador_de_cores";
    private static final String CHAVE_RECORDE = "recorde";
    private static final String CHAVE_JOGADOR = "jogador";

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
}
