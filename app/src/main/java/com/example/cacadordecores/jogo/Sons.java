package com.example.cacadordecores.jogo;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import com.example.cacadordecores.R;

/**
 * Efeitos sonoros do jogo. Usa SoundPool, que serve pra sons curtos tocados varias vezes.
 * Os arquivos ficam em res/raw.
 */
public class Sons {

    private final SoundPool pool;
    private final int acerto;
    private final int erro;
    private final int bonus;
    private final int contagem;
    private final int largada;
    private final int trocaCor;
    private final int fim;

    public Sons(Context context) {
        AudioAttributes atributos = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(atributos)
                .build();

        acerto = pool.load(context, R.raw.som_acerto, 1);
        erro = pool.load(context, R.raw.som_erro, 1);
        bonus = pool.load(context, R.raw.som_bonus, 1);
        contagem = pool.load(context, R.raw.som_contagem, 1);
        largada = pool.load(context, R.raw.som_largada, 1);
        trocaCor = pool.load(context, R.raw.som_troca_cor, 1);
        fim = pool.load(context, R.raw.som_fim, 1);
    }

    /** O som de acerto fica mais agudo conforme o combo aumenta. */
    public void tocarAcerto(int combo) {
        float velocidade = 1f + 0.1f * (combo - 1);
        pool.play(acerto, 0.8f, 0.8f, 1, 0, velocidade);
    }

    public void tocarErro() {
        tocar(erro);
    }

    public void tocarBonus() {
        tocar(bonus);
    }

    public void tocarContagem() {
        tocar(contagem);
    }

    public void tocarLargada() {
        tocar(largada);
    }

    public void tocarTrocaCor() {
        tocar(trocaCor);
    }

    public void tocarFim() {
        tocar(fim);
    }

    private void tocar(int id) {
        pool.play(id, 1f, 1f, 1, 0, 1f);
    }

    public void liberar() {
        pool.release();
    }
}
