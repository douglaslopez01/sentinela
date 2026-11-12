package br.com.vagasmonitor.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import java.util.List;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import br.com.vagasmonitor.app.R;
import br.com.vagasmonitor.app.dados.VagaEntity;
import br.com.vagasmonitor.app.databinding.FragmentListaVagasBinding;
import br.com.vagasmonitor.app.trabalho.AgendadorMonitoramento;

/** Lista de vagas de uma aba (Corumbá, Dev Remoto ou Favoritas). */
public class ListaVagasFragment extends Fragment implements VagaAdapter.Acoes {

    private static final String ARG_ABA = "aba";

    private FragmentListaVagasBinding b;
    private VagasViewModel viewModel;
    private Aba aba;

    static ListaVagasFragment para(Aba aba) {
        Bundle args = new Bundle();
        args.putString(ARG_ABA, aba.name());
        ListaVagasFragment f = new ListaVagasFragment();
        f.setArguments(args);
        return f;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentListaVagasBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        aba = Aba.valueOf(requireArguments().getString(ARG_ABA));
        viewModel = new ViewModelProvider(requireActivity()).get(VagasViewModel.class);

        VagaAdapter adapter = new VagaAdapter(this);
        b.lista.setAdapter(adapter);

        b.atualizar.setOnRefreshListener(viewModel::buscarAgora);
        viewModel.buscaEmAndamento().observe(getViewLifecycleOwner(),
                infos -> b.atualizar.setRefreshing(AgendadorMonitoramento.estaBuscando(infos)));

        viewModel.vagas(aba).observe(getViewLifecycleOwner(), vagas -> {
            adapter.submitList(vagas);
            mostrarMensagemSeVazia(vagas);
        });
    }

    private void mostrarMensagemSeVazia(List<VagaEntity> vagas) {
        boolean vazia = vagas == null || vagas.isEmpty();
        b.vazio.setVisibility(vazia ? View.VISIBLE : View.GONE);
        if (aba == Aba.FAVORITAS) {
            b.vazio.setText(R.string.vazio_favoritas);
        } else if (aba == Aba.WHATSAPP) {
            b.vazio.setText(R.string.vazio_whatsapp);
        } else {
            b.vazio.setText(R.string.vazio_vagas);
        }
    }

    /** Ao sair da aba, as vagas que o usuário já viu deixam de ser "novas". */
    @Override
    public void onPause() {
        super.onPause();
        if (aba.getCategoria() != null) {
            viewModel.marcarCategoriaVista(aba.getCategoria());
        }
    }

    @Override
    public void abrir(VagaEntity vaga) {
        viewModel.marcarVista(vaga);
        if (vaga.ehDoWhatsApp()) {
            DetalheVagaWhatsApp.mostrar(requireContext(), vaga);
        } else {
            Navegador.abrir(requireContext(), vaga.url);
        }
    }

    @Override
    public void alternarFavorita(VagaEntity vaga) {
        viewModel.alternarFavorita(vaga);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
