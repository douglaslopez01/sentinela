package br.com.vagasmonitor.core.monitor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import br.com.vagasmonitor.core.fonte.FonteDeVagas;
import br.com.vagasmonitor.core.modelo.Vaga;

/**
 * Coração do sistema: consulta todas as fontes, aplica os filtros e
 * remove vagas repetidas.
 */
public class MonitorDeVagas {

    private static final int BUSCAS_SIMULTANEAS = 4;
    /** Generoso de propósito: as buscas no LinkedIn esperam a vez (7 s entre elas) e podem pausar após um 429. */
    private static final long TEMPO_MAXIMO_POR_FONTE_SEGUNDOS = 600;

    private final List<FonteMonitorada> fontes;

    public MonitorDeVagas(List<FonteMonitorada> fontes) {
        this.fontes = new ArrayList<>(fontes);
    }

    public ResultadoMonitoramento executar() {
        ExecutorService executor = Executors.newFixedThreadPool(BUSCAS_SIMULTANEAS);
        try {
            List<Future<List<Vaga>>> buscas = new ArrayList<>();
            for (FonteMonitorada fm : fontes) {
                buscas.add(executor.submit(() -> buscarEFiltrar(fm)));
            }

            List<Vaga> encontradas = new ArrayList<>();
            Map<String, String> erros = new LinkedHashMap<>();
            for (int i = 0; i < buscas.size(); i++) {
                FonteDeVagas fonte = fontes.get(i).getFonte();
                try {
                    encontradas.addAll(buscas.get(i).get(TEMPO_MAXIMO_POR_FONTE_SEGUNDOS, TimeUnit.SECONDS));
                } catch (ExecutionException e) {
                    erros.merge(fonte.nome(), mensagem(e.getCause()), (a, b) -> a);
                } catch (TimeoutException e) {
                    erros.merge(fonte.nome(), "demorou demais para responder", (a, b) -> a);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    erros.put(fonte.nome(), "busca interrompida");
                    break;
                }
            }
            return new ResultadoMonitoramento(semDuplicadas(encontradas), erros);
        } finally {
            executor.shutdownNow();
        }
    }

    private static List<Vaga> buscarEFiltrar(FonteMonitorada fm) throws Exception {
        List<Vaga> aprovadas = new ArrayList<>();
        for (Vaga vaga : fm.getFonte().buscar()) {
            if (fm.getFiltro().aceita(vaga)) {
                aprovadas.add(vaga);
            }
        }
        return aprovadas;
    }

    /**
     * Remove repetidas pelo id e também a mesma vaga vinda de fontes diferentes
     * (mesmo título + mesma empresa na mesma categoria). Mantém a primeira.
     */
    static List<Vaga> semDuplicadas(List<Vaga> vagas) {
        Set<String> ids = new HashSet<>();
        Set<String> chaves = new HashSet<>();
        List<Vaga> unicas = new ArrayList<>();
        for (Vaga v : vagas) {
            String chave = v.getCategoria() + "|" + v.chaveDuplicidade();
            if (ids.add(v.getId()) && chaves.add(chave)) {
                unicas.add(v);
            }
        }
        return unicas;
    }

    private static String mensagem(Throwable t) {
        if (t == null) {
            return "erro desconhecido";
        }
        String msg = t.getMessage();
        return msg == null || msg.isEmpty() ? t.getClass().getSimpleName() : msg;
    }
}
