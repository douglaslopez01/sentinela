package br.com.vagasmonitor.app.dados;

import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import androidx.lifecycle.LiveData;
import androidx.room.RoomDatabase;

import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Vaga;

/**
 * Única porta de acesso às vagas salvas. Telas e o serviço em segundo plano
 * falam com o repositório, nunca direto com o banco.
 */
public class VagaRepositorio {

    /** Vaga que sumiu da fonte há mais que isso é considerada encerrada. */
    private static final long PRAZO_ENCERRADA_MS = TimeUnit.DAYS.toMillis(3);
    /** Vagas do WhatsApp não têm como "sumir da fonte": ficam por este prazo. */
    private static final long PRAZO_WHATSAPP_MS = TimeUnit.DAYS.toMillis(30);

    /** Escritas disparadas pela tela rodam fora da thread principal. */
    private static final ExecutorService ESCRITAS = Executors.newSingleThreadExecutor();

    private final RoomDatabase banco;
    private final VagaDao dao;

    public VagaRepositorio(Context context) {
        BancoDeDados bd = BancoDeDados.get(context);
        this.banco = bd;
        this.dao = bd.vagaDao();
    }

    // ----- leitura (para as telas) -----

    public LiveData<List<VagaEntity>> listar(Categoria categoria) {
        return dao.listarPorCategoria(categoria.name());
    }

    public LiveData<List<VagaEntity>> listarFavoritas() {
        return dao.listarFavoritas();
    }

    public LiveData<Integer> contarNovas(Categoria categoria) {
        return dao.contarNovas(categoria.name());
    }

    // ----- escrita disparada pela tela (assíncrona) -----

    public void alternarFavorita(VagaEntity vaga) {
        boolean nova = !vaga.favorita;
        ESCRITAS.execute(() -> dao.definirFavorita(vaga.id, nova));
    }

    public void marcarVista(String id) {
        ESCRITAS.execute(() -> dao.marcarVista(id));
    }

    public void marcarCategoriaVista(Categoria categoria) {
        ESCRITAS.execute(() -> dao.marcarCategoriaVista(categoria.name()));
    }

    public void marcarTodasVistas() {
        ESCRITAS.execute(dao::marcarTodasVistas);
    }

    // ----- escrita do serviço em segundo plano (síncrona) -----

    /**
     * Guarda o resultado de uma busca e devolve só as vagas que ainda não
     * existiam no banco (as que merecem notificação).
     */
    public List<VagaEntity> salvarResultado(List<Vaga> encontradas) {
        long agora = System.currentTimeMillis();
        List<VagaEntity> novas = new ArrayList<>();

        banco.runInTransaction(() -> {
            Set<String> existentes = new HashSet<>(dao.listarIds());
            List<String> ids = new ArrayList<>();
            for (Vaga v : encontradas) {
                ids.add(v.getId());
                if (!existentes.contains(v.getId())) {
                    novas.add(VagaEntity.de(v, agora));
                }
            }
            dao.inserir(novas);
            if (!ids.isEmpty()) {
                dao.marcarAindaPublicadas(ids, agora);
            }
            dao.removerEncerradas(agora - PRAZO_ENCERRADA_MS);
        });
        limparWhatsAppAntigas(agora);
        return novas;
    }

    /**
     * Guarda uma vaga vinda do WhatsApp (síncrono: chame fora da thread principal).
     *
     * @return true se era nova; false se a mesma vaga já tinha sido salva antes
     */
    public boolean salvarDoWhatsApp(VagaEntity vaga) {
        return dao.inserirUma(vaga) != -1;
    }

    /** Mensagens do WhatsApp ficam 30 dias (favoritas ficam para sempre). Apaga os prints junto. */
    private void limparWhatsAppAntigas(long agora) {
        long limite = agora - PRAZO_WHATSAPP_MS;
        for (String caminho : dao.imagensWhatsAppAntigas(limite)) {
            //noinspection ResultOfMethodCallIgnored
            new File(caminho).delete();
        }
        dao.removerWhatsAppAntigas(limite);
    }
}
