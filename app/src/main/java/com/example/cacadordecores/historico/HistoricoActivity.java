package com.example.cacadordecores.historico;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cacadordecores.R;
import com.example.cacadordecores.dados.Jogada;
import com.example.cacadordecores.rede.WebServiceClient;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.List;

/**
 * Tela "Historico de Jogadas": mostra as 10 ultimas partidas ou o ranking top 10,
 * sempre buscando do WebService (GET).
 */
public class HistoricoActivity extends AppCompatActivity {

    private RecyclerView recycler;
    private ProgressBar progresso;
    private LinearLayout painelMensagem;
    private TextView txtMensagem;
    private Button btnTentarNovamente;
    private MaterialButtonToggleGroup grupoAbas;

    private final JogadaAdapter adapter = new JogadaAdapter();
    private boolean mostrandoRanking = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historico);

        recycler = findViewById(R.id.recyclerJogadas);
        progresso = findViewById(R.id.progresso);
        painelMensagem = findViewById(R.id.painelMensagem);
        txtMensagem = findViewById(R.id.txtMensagem);
        btnTentarNovamente = findViewById(R.id.btnTentarNovamente);
        grupoAbas = findViewById(R.id.grupoAbas);

        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        grupoAbas.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                mostrandoRanking = checkedId == R.id.btnRanking;
                carregar();
            }
        });
        btnTentarNovamente.setOnClickListener(v -> carregar());
        findViewById(R.id.btnVoltar).setOnClickListener(v -> finish());

        carregar();
    }

    private void carregar() {
        progresso.setVisibility(View.VISIBLE);
        painelMensagem.setVisibility(View.GONE);
        recycler.setVisibility(View.GONE);

        final boolean ranking = mostrandoRanking;
        WebServiceClient.Callback<List<Jogada>> callback = new WebServiceClient.Callback<List<Jogada>>() {
            @Override
            public void onSucesso(List<Jogada> lista) {
                if (isFinishing() || isDestroyed() || ranking != mostrandoRanking) {
                    return; // usuario saiu da tela ou trocou de aba enquanto carregava
                }
                progresso.setVisibility(View.GONE);
                if (lista.isEmpty()) {
                    mostrarMensagem(getString(R.string.lista_vazia), false);
                } else {
                    adapter.setDados(lista, ranking);
                    recycler.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onErro(String mensagem) {
                if (isFinishing() || isDestroyed() || ranking != mostrandoRanking) {
                    return;
                }
                progresso.setVisibility(View.GONE);
                mostrarMensagem(getString(R.string.erro_rede), true);
            }
        };

        if (ranking) {
            WebServiceClient.buscarRanking(callback);
        } else {
            WebServiceClient.buscarRecentes(callback);
        }
    }

    private void mostrarMensagem(String texto, boolean erro) {
        txtMensagem.setText(texto);
        btnTentarNovamente.setVisibility(erro ? View.VISIBLE : View.GONE);
        painelMensagem.setVisibility(View.VISIBLE);
        recycler.setVisibility(View.GONE);
    }
}
