package br.com.vagasmonitor.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import br.com.vagasmonitor.app.R;
import br.com.vagasmonitor.app.databinding.FragmentSitesBinding;
import br.com.vagasmonitor.app.databinding.ItemSiteBinding;
import br.com.vagasmonitor.core.config.SiteExterno;
import br.com.vagasmonitor.core.config.SitesExternos;
import br.com.vagasmonitor.core.modelo.Categoria;

/**
 * Aba "Mais sites": atalhos para Glassdoor, Indeed, Catho etc. com a busca
 * já preenchida. Esses sites bloqueiam leitura automática, então o app
 * apenas os abre no navegador.
 */
public class SitesFragment extends Fragment {

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        FragmentSitesBinding b = FragmentSitesBinding.inflate(inflater, container, false);

        for (Categoria categoria : Categoria.values()) {
            if (categoria == Categoria.WHATSAPP) {
                continue; // não há sites externos para essa categoria
            }
            TextView cabecalho = (TextView) inflater.inflate(R.layout.item_cabecalho, b.conteudo, false);
            cabecalho.setText(categoria.getDescricao());
            b.conteudo.addView(cabecalho);

            for (SiteExterno site : SitesExternos.todos()) {
                if (site.getCategoria() == categoria) {
                    b.conteudo.addView(criarItem(inflater, b.conteudo, site));
                }
            }
        }
        return b.getRoot();
    }

    private View criarItem(LayoutInflater inflater, ViewGroup pai, SiteExterno site) {
        ItemSiteBinding item = ItemSiteBinding.inflate(inflater, pai, false);
        item.nome.setText(site.getNome());
        item.descricao.setText(site.getDescricao());
        item.getRoot().setOnClickListener(v -> Navegador.abrir(requireContext(), site.getUrl()));
        return item.getRoot();
    }
}
