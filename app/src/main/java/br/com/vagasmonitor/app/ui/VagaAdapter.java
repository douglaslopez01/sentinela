package br.com.vagasmonitor.app.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import br.com.vagasmonitor.app.R;
import br.com.vagasmonitor.app.dados.VagaEntity;
import br.com.vagasmonitor.app.databinding.ItemVagaBinding;
import br.com.vagasmonitor.core.modelo.Modalidade;

/** Desenha cada vaga da lista como um cartão. */
class VagaAdapter extends ListAdapter<VagaEntity, VagaAdapter.CartaoVaga> {

    /** O que fazer quando o usuário toca no cartão ou na estrela. */
    interface Acoes {
        void abrir(VagaEntity vaga);

        void alternarFavorita(VagaEntity vaga);
    }

    private final Acoes acoes;

    VagaAdapter(Acoes acoes) {
        super(new DiffUtil.ItemCallback<VagaEntity>() {
            @Override
            public boolean areItemsTheSame(@NonNull VagaEntity a, @NonNull VagaEntity b) {
                return a.id.equals(b.id);
            }

            @Override
            public boolean areContentsTheSame(@NonNull VagaEntity a, @NonNull VagaEntity b) {
                return a.mesmoConteudo(b);
            }
        });
        this.acoes = acoes;
    }

    @NonNull
    @Override
    public CartaoVaga onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new CartaoVaga(ItemVagaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull CartaoVaga holder, int position) {
        holder.mostrar(getItem(position));
    }

    class CartaoVaga extends RecyclerView.ViewHolder {

        private final ItemVagaBinding b;

        CartaoVaga(ItemVagaBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void mostrar(VagaEntity vaga) {
            Context ctx = b.getRoot().getContext();

            b.titulo.setText(vaga.titulo);
            b.empresa.setText(vaga.empresa);
            b.local.setText(textoLocal(ctx, vaga));
            b.fonte.setText(textoFonte(ctx, vaga));
            b.selloNova.setVisibility(vaga.nova ? View.VISIBLE : View.GONE);

            b.favorito.setImageResource(vaga.favorita ? R.drawable.ic_estrela_cheia : R.drawable.ic_estrela_vazia);
            b.favorito.setContentDescription(ctx.getString(
                    vaga.favorita ? R.string.desfavoritar : R.string.favoritar));

            b.getRoot().setOnClickListener(v -> acoes.abrir(vaga));
            b.favorito.setOnClickListener(v -> acoes.alternarFavorita(vaga));
        }

        private String textoLocal(Context ctx, VagaEntity vaga) {
            if (vaga.ehDoWhatsApp()) {
                String tipo = ctx.getString(vaga.imagem != null ? R.string.whatsapp_print : R.string.whatsapp_mensagem);
                boolean temLocal = vaga.local != null && !vaga.local.isEmpty();
                return temLocal ? ctx.getString(R.string.local_e_modalidade, vaga.local, tipo) : tipo;
            }
            String modalidade = Modalidade.valueOf(vaga.modalidade).getDescricao();
            boolean temLocal = vaga.local != null && !vaga.local.trim().isEmpty();
            return temLocal ? ctx.getString(R.string.local_e_modalidade, vaga.local, modalidade) : modalidade;
        }

        private String textoFonte(Context ctx, VagaEntity vaga) {
            String quando = Formatos.dataRelativa(ctx, vaga.publicadaEm > 0 ? vaga.publicadaEm : vaga.encontradaEm);
            return quando.isEmpty() ? vaga.fonte : ctx.getString(R.string.fonte_e_data, vaga.fonte, quando);
        }
    }
}
