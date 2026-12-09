package com.example.cacadordecores.jogo;

/**
 * Um circulo que aparece na tela. Ele vai encolhendo e some quando a vida acaba.
 */
public class Circulo {

    /** Indice da cor em JogoView.CORES, ou BONUS para o circulo dourado de tempo extra. */
    public static final int BONUS = -1;

    public final float x;
    public final float y;
    public final float raioMaximo;
    public final int indiceCor;
    public final long vidaMs;
    public long idadeMs = 0;

    public Circulo(float x, float y, float raioMaximo, int indiceCor, long vidaMs) {
        this.x = x;
        this.y = y;
        this.raioMaximo = raioMaximo;
        this.indiceCor = indiceCor;
        this.vidaMs = vidaMs;
    }

    /** 0 = acabou de nascer, 1 = vai sumir. */
    public float progresso() {
        return Math.min(1f, idadeMs / (float) vidaMs);
    }

    /** Encolhe de 100% ate 45% do tamanho. */
    public float raioAtual() {
        return raioMaximo * (1f - 0.55f * progresso());
    }

    public boolean expirou() {
        return idadeMs >= vidaMs;
    }

    public boolean contem(float px, float py) {
        float r = raioAtual() * 1.15f; // uma folguinha pro dedo
        float dx = px - x;
        float dy = py - y;
        return dx * dx + dy * dy <= r * r;
    }
}
