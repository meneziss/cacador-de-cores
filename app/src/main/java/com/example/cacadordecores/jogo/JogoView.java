package com.example.cacadordecores.jogo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * View onde o jogo acontece. Desenha os circulos no Canvas e trata os toques.
 *
 * Regras:
 * - Tocar num circulo da cor alvo: +10 pontos x combo (combo sobe a cada 5 acertos seguidos, ate x5)
 * - Tocar na cor errada: -15 pontos, -2 segundos e o combo zera
 * - Deixar um circulo da cor alvo sumir: combo zera
 * - Circulo dourado: +3 segundos
 * - A cor alvo muda a cada 8 segundos e os circulos aparecem cada vez mais rapido
 */
public class JogoView extends View {

    public static final int[] CORES = {
            Color.parseColor("#F44336"),
            Color.parseColor("#2196F3"),
            Color.parseColor("#4CAF50"),
            Color.parseColor("#FFEB3B")
    };
    public static final String[] NOMES_CORES = {"VERMELHO", "AZUL", "VERDE", "AMARELO"};
    private static final int COR_BONUS = Color.parseColor("#FFC400");

    public static final long TEMPO_TOTAL_MS = 45000;
    private static final long TEMPO_CONTAGEM_MS = 3000;
    private static final long TROCA_COR_MS = 8000;
    private static final int MAX_CIRCULOS = 9;

    private static final int ESTADO_CONTAGEM = 0;
    private static final int ESTADO_JOGANDO = 1;
    private static final int ESTADO_FIM = 2;

    /** Avisa a Activity sobre o que acontece no jogo (pra atualizar o placar). */
    public interface Listener {
        void onPlacarMudou(int pontos, int combo);

        void onTempoMudou(long tempoRestanteMs, long tempoTotalMs);

        void onCorAlvoMudou(int indiceCor);

        void onFimDeJogo(int pontos, int acertos, int erros, int duracaoSegundos);
    }

    private Listener listener;
    private Sons sons;
    private final Random random = new Random();
    private final List<Circulo> circulos = new ArrayList<>();
    private final List<Efeito> efeitos = new ArrayList<>();

    private final Paint paintCirculo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBorda = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintTexto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintFlash = new Paint();
    private final Paint paintRelogio = new Paint(Paint.ANTI_ALIAS_FLAG);

    private int estado;
    private boolean pausado = false;
    private long ultimoFrame = 0;

    private long tempoContagem;
    private long tempoRestante;
    private long tempoJogado;
    private long proximoSpawn;
    private long proximaTrocaCor;

    private int corAlvo;
    private int pontos;
    private int acertos;
    private int erros;
    private int sequencia;
    private int combo;

    private int ultimoNumeroContagem;

    // flashes de feedback (1 = forte, 0 = apagado)
    private float flashErro = 0f;
    private float flashTroca = 0f;

    /** Texto subindo (+20, -15...) ou anel expandindo depois de um toque. */
    private static class Efeito {
        float x, y;
        String texto;
        int cor;
        long idade = 0;
        boolean anel;
        float raio;

        Efeito(float x, float y, String texto, int cor, boolean anel, float raio) {
            this.x = x;
            this.y = y;
            this.texto = texto;
            this.cor = cor;
            this.anel = anel;
            this.raio = raio;
        }
    }

    public JogoView(Context context) {
        super(context);
        init();
    }

    public JogoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paintBorda.setStyle(Paint.Style.STROKE);
        paintBorda.setColor(Color.WHITE);
        paintTexto.setTextAlign(Paint.Align.CENTER);
        paintTexto.setFakeBoldText(true);
        paintFlash.setStyle(Paint.Style.FILL);
        paintRelogio.setStyle(Paint.Style.STROKE);
        paintRelogio.setColor(Color.parseColor("#5D4037"));
        reiniciar();
    }

    public void setSons(Sons sons) {
        this.sons = sons;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
        avisarTudo();
    }

    /** Comeca uma partida nova do zero (usado tambem no "Jogar novamente"). */
    public void reiniciar() {
        circulos.clear();
        efeitos.clear();
        estado = ESTADO_CONTAGEM;
        tempoContagem = TEMPO_CONTAGEM_MS;
        ultimoNumeroContagem = 0;
        tempoRestante = TEMPO_TOTAL_MS;
        tempoJogado = 0;
        proximoSpawn = 0;
        proximaTrocaCor = TROCA_COR_MS;
        corAlvo = random.nextInt(CORES.length);
        pontos = 0;
        acertos = 0;
        erros = 0;
        sequencia = 0;
        combo = 1;
        flashErro = 0f;
        flashTroca = 0f;
        ultimoFrame = 0;
        avisarTudo();
        invalidate();
    }

    public void pausar() {
        pausado = true;
    }

    public void continuar() {
        pausado = false;
        ultimoFrame = 0;
        invalidate();
    }

    /** true enquanto a partida nao terminou (contagem ou jogando). */
    public boolean emAndamento() {
        return estado != ESTADO_FIM;
    }

    private void avisarTudo() {
        if (listener != null) {
            listener.onPlacarMudou(pontos, combo);
            listener.onTempoMudou(tempoRestante, TEMPO_TOTAL_MS);
            listener.onCorAlvoMudou(corAlvo);
        }
    }

    // ======================= LOOP DO JOGO =======================

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        long agora = SystemClock.uptimeMillis();
        long dt = ultimoFrame == 0 ? 0 : agora - ultimoFrame;
        ultimoFrame = agora;
        if (dt > 50) {
            dt = 50; // evita "pulos" se o aparelho travar um pouco
        }

        if (!pausado && estado != ESTADO_FIM) {
            atualizar(dt);
        }

        desenhar(canvas);

        if (!pausado && estado != ESTADO_FIM) {
            postInvalidateOnAnimation();
        }
    }

    private void atualizar(long dt) {
        atualizarEfeitos(dt);

        if (estado == ESTADO_CONTAGEM) {
            tempoContagem -= dt;
            int numero = (int) Math.ceil(tempoContagem / 1000.0);
            if (numero > 0 && numero != ultimoNumeroContagem) {
                ultimoNumeroContagem = numero;
                if (sons != null) {
                    sons.tocarContagem();
                }
            }
            if (tempoContagem <= 0) {
                estado = ESTADO_JOGANDO;
                if (sons != null) {
                    sons.tocarLargada();
                }
            }
            return;
        }

        tempoJogado += dt;
        tempoRestante -= dt;
        if (listener != null) {
            listener.onTempoMudou(Math.max(0, tempoRestante), TEMPO_TOTAL_MS);
        }

        if (tempoRestante <= 0) {
            terminar();
            return;
        }

        // troca da cor alvo
        proximaTrocaCor -= dt;
        if (proximaTrocaCor <= 0) {
            int nova;
            do {
                nova = random.nextInt(CORES.length);
            } while (nova == corAlvo);
            corAlvo = nova;
            proximaTrocaCor = TROCA_COR_MS;
            flashTroca = 1f;
            if (sons != null) {
                sons.tocarTrocaCor();
            }
            if (listener != null) {
                listener.onCorAlvoMudou(corAlvo);
            }
        }

        // circulos envelhecem
        Iterator<Circulo> it = circulos.iterator();
        while (it.hasNext()) {
            Circulo c = it.next();
            c.idadeMs += dt;
            if (c.expirou()) {
                it.remove();
                if (c.indiceCor == corAlvo && sequencia > 0) {
                    // deixou passar um da cor certa
                    sequencia = 0;
                    combo = 1;
                    efeitos.add(new Efeito(c.x, c.y, "perdeu!", Color.LTGRAY, false, 0));
                    if (listener != null) {
                        listener.onPlacarMudou(pontos, combo);
                    }
                }
            }
        }

        // nascem novos circulos
        proximoSpawn -= dt;
        if (proximoSpawn <= 0) {
            criarCirculo();
            proximoSpawn = intervaloSpawn();
        }

        flashErro = Math.max(0f, flashErro - dt / 400f);
        flashTroca = Math.max(0f, flashTroca - dt / 600f);
    }

    /** 0 no comeco e 1 no final da partida. Usado pra aumentar a dificuldade. */
    private float dificuldade() {
        return Math.min(1f, tempoJogado / (float) TEMPO_TOTAL_MS);
    }

    private long intervaloSpawn() {
        return (long) (850 - 480 * dificuldade());
    }

    private long vidaCirculo() {
        return (long) (2400 - 1000 * dificuldade());
    }

    private void criarCirculo() {
        if (circulos.size() >= MAX_CIRCULOS || getWidth() == 0) {
            return;
        }
        float raio = Math.min(getWidth(), getHeight()) * 0.085f;

        // tenta achar um lugar sem encostar nos outros circulos
        for (int tentativa = 0; tentativa < 12; tentativa++) {
            float x = raio + random.nextFloat() * (getWidth() - 2 * raio);
            float y = raio + random.nextFloat() * (getHeight() - 2 * raio);
            boolean livre = true;
            for (Circulo outro : circulos) {
                float dx = outro.x - x;
                float dy = outro.y - y;
                float minimo = outro.raioMaximo + raio + 8;
                if (dx * dx + dy * dy < minimo * minimo) {
                    livre = false;
                    break;
                }
            }
            if (livre) {
                int cor;
                if (random.nextFloat() < 0.06f && !temBonusNaTela()) {
                    cor = Circulo.BONUS;
                } else if (random.nextFloat() < 0.38f) {
                    cor = corAlvo; // garante que sempre tenha bastante da cor certa
                } else {
                    cor = random.nextInt(CORES.length);
                }
                long vida = cor == Circulo.BONUS ? 1500 : vidaCirculo();
                circulos.add(new Circulo(x, y, raio, cor, vida));
                return;
            }
        }
    }

    private boolean temBonusNaTela() {
        for (Circulo c : circulos) {
            if (c.indiceCor == Circulo.BONUS) {
                return true;
            }
        }
        return false;
    }

    private void atualizarEfeitos(long dt) {
        Iterator<Efeito> it = efeitos.iterator();
        while (it.hasNext()) {
            Efeito e = it.next();
            e.idade += dt;
            if (e.idade > 700) {
                it.remove();
            }
        }
    }

    private void terminar() {
        estado = ESTADO_FIM;
        tempoRestante = 0;
        circulos.clear();
        invalidate();
        if (sons != null) {
            sons.tocarFim();
        }
        if (listener != null) {
            int duracao = Math.round(tempoJogado / 1000f);
            listener.onFimDeJogo(pontos, acertos, erros, duracao);
        }
    }

    // ======================= TOQUE =======================

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() != MotionEvent.ACTION_DOWN) {
            return true;
        }
        if (estado != ESTADO_JOGANDO || pausado) {
            return true;
        }

        float tx = event.getX();
        float ty = event.getY();

        // percorre de tras pra frente pra pegar o que esta desenhado por cima
        for (int i = circulos.size() - 1; i >= 0; i--) {
            Circulo c = circulos.get(i);
            if (c.contem(tx, ty)) {
                circulos.remove(i);
                tratarToque(c);
                performClick();
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void tratarToque(Circulo c) {
        if (c.indiceCor == Circulo.BONUS) {
            tempoRestante += 3000;
            efeitos.add(new Efeito(c.x, c.y, "+3s", COR_BONUS, false, 0));
            efeitos.add(new Efeito(c.x, c.y, null, COR_BONUS, true, c.raioAtual()));
            if (sons != null) {
                sons.tocarBonus();
            }
        } else if (c.indiceCor == corAlvo) {
            acertos++;
            sequencia++;
            combo = Math.min(5, 1 + sequencia / 5);
            int ganho = 10 * combo;
            pontos += ganho;
            efeitos.add(new Efeito(c.x, c.y, "+" + ganho, Color.parseColor("#69F0AE"), false, 0));
            efeitos.add(new Efeito(c.x, c.y, null, Color.parseColor("#69F0AE"), true, c.raioAtual()));
            if (sons != null) {
                sons.tocarAcerto(combo);
            }
        } else {
            erros++;
            sequencia = 0;
            combo = 1;
            pontos = Math.max(0, pontos - 15);
            tempoRestante -= 2000;
            flashErro = 1f;
            efeitos.add(new Efeito(c.x, c.y, "-15  -2s", Color.parseColor("#FF5252"), false, 0));
            if (sons != null) {
                sons.tocarErro();
            }
        }
        if (listener != null) {
            listener.onPlacarMudou(pontos, combo);
        }
    }

    // ======================= DESENHO =======================

    private void desenhar(Canvas canvas) {
        float densidade = getResources().getDisplayMetrics().density;

        // circulos
        paintBorda.setStrokeWidth(3 * densidade);
        for (Circulo c : circulos) {
            int cor = c.indiceCor == Circulo.BONUS ? COR_BONUS : CORES[c.indiceCor];
            // nos ultimos 25% da vida ele vai ficando transparente
            int alpha = c.progresso() > 0.75f ? (int) (255 * (1f - c.progresso()) / 0.25f) : 255;
            alpha = Math.max(40, alpha);
            paintCirculo.setColor(cor);
            paintCirculo.setAlpha(alpha);
            paintBorda.setAlpha(alpha);
            float r = c.raioAtual();
            canvas.drawCircle(c.x, c.y, r, paintCirculo);
            canvas.drawCircle(c.x, c.y, r, paintBorda);
            if (c.indiceCor == Circulo.BONUS) {
                desenharRelogio(canvas, c.x, c.y, r * 0.6f, densidade);
            }
        }

        // efeitos de toque
        for (Efeito e : efeitos) {
            float t = e.idade / 700f;
            int alpha = (int) (255 * (1f - t));
            if (e.anel) {
                paintBorda.setColor(e.cor);
                paintBorda.setAlpha(alpha);
                canvas.drawCircle(e.x, e.y, e.raio * (1f + t), paintBorda);
                paintBorda.setColor(Color.WHITE);
            } else {
                paintTexto.setColor(e.cor);
                paintTexto.setAlpha(alpha);
                paintTexto.setTextSize(22 * densidade);
                canvas.drawText(e.texto, e.x, e.y - t * 60 * densidade, paintTexto);
            }
        }

        // flash vermelho quando erra
        if (flashErro > 0) {
            paintFlash.setColor(Color.RED);
            paintFlash.setAlpha((int) (110 * flashErro));
            canvas.drawRect(0, 0, getWidth(), getHeight(), paintFlash);
        }
        // flash da nova cor quando a cor alvo troca
        if (flashTroca > 0) {
            paintFlash.setColor(CORES[corAlvo]);
            paintFlash.setAlpha((int) (90 * flashTroca));
            canvas.drawRect(0, 0, getWidth(), getHeight(), paintFlash);
        }

        // contagem regressiva antes de comecar
        if (estado == ESTADO_CONTAGEM) {
            int numero = (int) Math.ceil(tempoContagem / 1000.0);
            paintTexto.setColor(Color.WHITE);
            paintTexto.setAlpha(255);
            paintTexto.setTextSize(96 * densidade);
            canvas.drawText(numero > 0 ? String.valueOf(numero) : "Já!",
                    getWidth() / 2f, getHeight() / 2f, paintTexto);
            paintTexto.setTextSize(20 * densidade);
            paintTexto.setColor(CORES[corAlvo]);
            canvas.drawText("Primeira cor: " + NOMES_CORES[corAlvo],
                    getWidth() / 2f, getHeight() / 2f + 60 * densidade, paintTexto);
        }
    }

    private void desenharRelogio(Canvas canvas, float x, float y, float r, float densidade) {
        Paint p = paintRelogio;
        p.setStrokeWidth(2.5f * densidade);
        canvas.drawCircle(x, y, r, p);
        canvas.drawLine(x, y, x, y - r * 0.7f, p);
        canvas.drawLine(x, y, x + r * 0.5f, y, p);
    }
}
