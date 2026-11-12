package br.com.vagasmonitor.app.ui;

import android.app.Application;

import java.util.List;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.work.WorkInfo;

import br.com.vagasmonitor.app.dados.VagaEntity;
import br.com.vagasmonitor.app.dados.VagaRepositorio;
import br.com.vagasmonitor.app.trabalho.AgendadorMonitoramento;
import br.com.vagasmonitor.core.modelo.Categoria;

/** Liga as telas aos dados. Sobrevive à rotação da tela. */
public class VagasViewModel extends AndroidViewModel {

    private final VagaRepositorio repositorio;

    public VagasViewModel(@NonNull Application app) {
        super(app);
        this.repositorio = new VagaRepositorio(app);
    }

    public LiveData<List<VagaEntity>> vagas(Aba aba) {
        return aba == Aba.FAVORITAS ? repositorio.listarFavoritas() : repositorio.listar(aba.getCategoria());
    }

    public LiveData<Integer> contarNovas(Categoria categoria) {
        return repositorio.contarNovas(categoria);
    }

    public LiveData<List<WorkInfo>> buscaEmAndamento() {
        return AgendadorMonitoramento.acompanharBuscaAgora(getApplication());
    }

    public void buscarAgora() {
        AgendadorMonitoramento.buscarAgora(getApplication());
    }

    public void alternarFavorita(VagaEntity vaga) {
        repositorio.alternarFavorita(vaga);
    }

    public void marcarVista(VagaEntity vaga) {
        repositorio.marcarVista(vaga.id);
    }

    public void marcarCategoriaVista(Categoria categoria) {
        repositorio.marcarCategoriaVista(categoria);
    }

    public void marcarTodasVistas() {
        repositorio.marcarTodasVistas();
    }
}
