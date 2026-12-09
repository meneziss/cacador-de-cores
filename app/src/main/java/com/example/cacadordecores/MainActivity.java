package com.example.cacadordecores;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cacadordecores.dados.Preferencias;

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

        edtJogador.setText(prefs.getJogador());

        btnNovaPartida.setOnClickListener(v -> {
            String nome = edtJogador.getText().toString().trim();
            if (nome.isEmpty()) {
                edtJogador.setError(getString(R.string.hint_jogador));
                edtJogador.requestFocus();
                return;
            }
            prefs.salvarJogador(nome);
            // TODO abrir a tela do jogo
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        txtRecorde.setText(getString(R.string.recorde_formato, prefs.getRecorde()));
    }
}
