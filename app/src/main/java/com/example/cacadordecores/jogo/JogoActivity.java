package com.example.cacadordecores.jogo;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.cacadordecores.R;
import com.example.cacadordecores.dados.Jogada;
import com.example.cacadordecores.dados.Preferencias;
import com.example.cacadordecores.rede.WebServiceClient;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class JogoActivity extends AppCompatActivity implements JogoView.Listener {

    private JogoView jogoView;
    private TextView txtPontos;
    private TextView txtCombo;
    private TextView txtTempo;
    private TextView txtCorAlvo;
    private ProgressBar barraTempo;

    private Preferencias prefs;
    private Sons sons;
    private int ultimoSegundoMostrado = -1;
    private boolean dialogoDesistenciaAberto = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_jogo);

        prefs = new Preferencias(this);

        txtPontos = findViewById(R.id.txtPontos);
        txtCombo = findViewById(R.id.txtCombo);
        txtTempo = findViewById(R.id.txtTempo);
        txtCorAlvo = findViewById(R.id.txtCorAlvo);
        barraTempo = findViewById(R.id.barraTempo);
        jogoView = findViewById(R.id.jogoView);

        sons = new Sons(this);
        jogoView.setSons(sons);
        jogoView.setListener(this);

        // botao/gesto "voltar" do Android durante a partida: pergunta antes de desistir
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (jogoView.emAndamento()) {
                    mostrarDialogoDesistencia();
                } else {
                    finish();
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        sons.liberar();
    }

    @Override
    protected void onPause() {
        super.onPause();
        jogoView.pausar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // se o alerta de desistencia estiver aberto, o jogo continua pausado
        if (!dialogoDesistenciaAberto) {
            jogoView.continuar();
        }
    }

    /** AlertDialog opcional do enunciado: confirma se o jogador quer mesmo desistir. */
    private void mostrarDialogoDesistencia() {
        jogoView.pausar();
        dialogoDesistenciaAberto = true;
        new AlertDialog.Builder(this)
                .setTitle(R.string.desistir_titulo)
                .setMessage(R.string.desistir_mensagem)
                .setCancelable(false)
                .setPositiveButton(R.string.btn_desistir, (dialog, which) -> {
                    dialogoDesistenciaAberto = false;
                    finish(); // partida abandonada nao conta e nao e enviada
                })
                .setNegativeButton(R.string.btn_continuar, (dialog, which) -> {
                    dialogoDesistenciaAberto = false;
                    jogoView.continuar();
                })
                .show();
    }

    // ---------------- eventos vindos do JogoView ----------------

    @Override
    public void onPlacarMudou(int pontos, int combo) {
        txtPontos.setText(getString(R.string.pontos_formato, pontos));
        txtCombo.setText(getString(R.string.combo_formato, combo));
        txtCombo.setAlpha(combo > 1 ? 1f : 0.4f);
        // pulinho no placar pra dar feedback
        txtPontos.animate().cancel();
        txtPontos.setScaleX(1.2f);
        txtPontos.setScaleY(1.2f);
        txtPontos.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
    }

    @Override
    public void onTempoMudou(long tempoRestanteMs, long tempoTotalMs) {
        int segundos = (int) Math.ceil(tempoRestanteMs / 1000.0);
        if (segundos != ultimoSegundoMostrado) {
            ultimoSegundoMostrado = segundos;
            txtTempo.setText(getString(R.string.tempo_formato, segundos));
            // ultimos 10 segundos ficam em vermelho
            txtTempo.setTextColor(getColor(segundos <= 10 ? R.color.vermelho : R.color.texto));
        }
        int progresso = (int) (1000 * Math.min(1.0, tempoRestanteMs / (double) tempoTotalMs));
        barraTempo.setProgress(progresso);
    }

    @Override
    public void onCorAlvoMudou(int indiceCor) {
        int cor = JogoView.CORES[indiceCor];
        txtCorAlvo.setText(getString(R.string.alvo_formato, JogoView.NOMES_CORES[indiceCor]));
        txtCorAlvo.setBackgroundTintList(ColorStateList.valueOf(cor));
        // amarelo com texto branco nao da pra ler
        txtCorAlvo.setTextColor(getColor(indiceCor == 3 ? R.color.texto_escuro : R.color.texto));
        txtCorAlvo.animate().cancel();
        txtCorAlvo.setScaleX(1.1f);
        txtCorAlvo.setScaleY(1.1f);
        txtCorAlvo.animate().scaleX(1f).scaleY(1f).setDuration(250).start();
    }

    @Override
    public void onFimDeJogo(int pontos, int acertos, int erros, int duracaoSegundos) {
        boolean recorde = pontos > prefs.getRecorde();
        if (recorde) {
            prefs.salvarRecorde(pontos);
        }

        String data = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        Jogada jogada = new Jogada(prefs.getJogador(), WebServiceClient.GRUPO, data, pontos, duracaoSegundos, recorde);
        enviarParaServidor(jogada);

        mostrarDialogoFim(pontos, acertos, erros, duracaoSegundos, recorde);
    }

    private void enviarParaServidor(Jogada jogada) {
        WebServiceClient.enviarJogada(jogada, new WebServiceClient.Callback<Void>() {
            @Override
            public void onSucesso(Void resultado) {
                Toast.makeText(getApplicationContext(), R.string.envio_ok, Toast.LENGTH_SHORT).show();
                // aproveita que tem internet e manda as que ficaram pra tras
                WebServiceClient.enviarPendentes(prefs, total -> { });
            }

            @Override
            public void onErro(String mensagem) {
                // sem internet: guarda pra mandar depois, o jogo continua normal
                prefs.adicionarPendente(jogada);
                Toast.makeText(getApplicationContext(), R.string.envio_falhou, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void mostrarDialogoFim(int pontos, int acertos, int erros, int duracao, boolean recorde) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(recorde ? R.string.fim_titulo_recorde : R.string.fim_titulo)
                .setMessage(getString(R.string.fim_mensagem, pontos, acertos, erros, duracao))
                .setCancelable(false)
                .setPositiveButton(R.string.btn_jogar_novamente, (dialog, which) -> {
                    ultimoSegundoMostrado = -1;
                    jogoView.reiniciar();
                })
                .setNegativeButton(R.string.btn_voltar, (dialog, which) -> finish())
                .show();
    }
}
