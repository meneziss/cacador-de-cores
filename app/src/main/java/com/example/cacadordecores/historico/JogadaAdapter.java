package com.example.cacadordecores.historico;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cacadordecores.R;
import com.example.cacadordecores.dados.Jogada;

import java.util.ArrayList;
import java.util.List;

public class JogadaAdapter extends RecyclerView.Adapter<JogadaAdapter.JogadaViewHolder> {

    private static final String[] MEDALHAS = {"🥇", "🥈", "🥉"};
    private static final int[] FUNDOS_PODIO = {R.drawable.bg_ouro, R.drawable.bg_prata, R.drawable.bg_bronze};

    private final List<Jogada> jogadas = new ArrayList<>();
    private boolean modoRanking = false;

    public void setDados(List<Jogada> novas, boolean ranking) {
        jogadas.clear();
        jogadas.addAll(novas);
        modoRanking = ranking;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public JogadaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_jogada, parent, false);
        return new JogadaViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull JogadaViewHolder holder, int position) {
        Jogada j = jogadas.get(position);
        View item = holder.itemView;

        holder.txtJogador.setText(j.getJogador());
        holder.txtDetalhe.setText(item.getContext().getString(R.string.item_detalhe, j.getData(), j.getDuracao()));
        holder.txtPontuacao.setText(String.valueOf(j.getPontuacao()));

        boolean podio = modoRanking && position < 3;
        if (podio) {
            // top 3 do ranking com destaque: ouro, prata e bronze
            item.setBackgroundResource(FUNDOS_PODIO[position]);
            holder.txtPosicao.setText(MEDALHAS[position]);
            int escuro = ContextCompat.getColor(item.getContext(), R.color.texto_escuro);
            holder.txtJogador.setTextColor(escuro);
            holder.txtDetalhe.setTextColor(escuro);
            holder.txtPontuacao.setTextColor(escuro);
            holder.txtPosicao.setTextSize(28);
        } else {
            item.setBackgroundResource(R.drawable.bg_card);
            holder.txtPosicao.setText(modoRanking ? (position + 1) + "º" : String.valueOf(position + 1));
            holder.txtJogador.setTextColor(ContextCompat.getColor(item.getContext(), R.color.texto));
            holder.txtDetalhe.setTextColor(ContextCompat.getColor(item.getContext(), R.color.texto_secundario));
            holder.txtPontuacao.setTextColor(ContextCompat.getColor(item.getContext(), R.color.destaque));
            holder.txtPosicao.setTextSize(20);
        }
    }

    @Override
    public int getItemCount() {
        return jogadas.size();
    }

    static class JogadaViewHolder extends RecyclerView.ViewHolder {
        final TextView txtPosicao;
        final TextView txtJogador;
        final TextView txtDetalhe;
        final TextView txtPontuacao;

        JogadaViewHolder(@NonNull View itemView) {
            super(itemView);
            txtPosicao = itemView.findViewById(R.id.txtPosicao);
            txtJogador = itemView.findViewById(R.id.txtJogador);
            txtDetalhe = itemView.findViewById(R.id.txtDetalhe);
            txtPontuacao = itemView.findViewById(R.id.txtPontuacao);
        }
    }
}
