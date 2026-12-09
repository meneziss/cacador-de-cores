package com.example.cacadordecores;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cacadordecores.dados.Preferencias;
import com.example.cacadordecores.historico.HistoricoActivity;
import com.example.cacadordecores.jogo.JogoActivity;
import com.example.cacadordecores.rede.WebServiceClient;

/**
 * Tela inicial: nome do jogo, recorde, nome do jogador e os botoes de nova partida e historico.
 */
public class MainActivity extends AppCompatActivity {

    private TextView txtRecorde;
    private EditText edtJogador;
    private Preferencias prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new Preferencias(this);

        txtRecorde = findViewById(R.id.txtRecorde);
        edtJogador = findViewById(R.id.edtJogador);
        Button btnNovaPartida = findViewById(R.id.btnNovaPartida);
        Button btnHistorico = findViewById(R.id.btnHistorico);

        edtJogador.setText(prefs.getJogador());

        btnNovaPartida.setOnClickListener(v -> {
            String nome = edtJogador.getText().toString().trim();
            if (nome.isEmpty()) {
                edtJogador.setError(getString(R.string.hint_jogador));
                edtJogador.requestFocus();
                return;
            }
            prefs.salvarJogador(nome);
            startActivity(new Intent(this, JogoActivity.class));
        });

        btnHistorico.setOnClickListener(v -> startActivity(new Intent(this, HistoricoActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        txtRecorde.setText(getString(R.string.recorde_formato, prefs.getRecorde()));

        // se ficou alguma partida sem enviar (sem internet), tenta de novo agora
        if (prefs.quantidadePendentes() > 0) {
            WebServiceClient.enviarPendentes(prefs, total -> {
                if (total > 0) {
                    Toast.makeText(this, getString(R.string.pendentes_enviadas, total), Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
}
