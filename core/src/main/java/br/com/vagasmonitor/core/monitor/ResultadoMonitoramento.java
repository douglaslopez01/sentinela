package br.com.vagasmonitor.core.monitor;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import br.com.vagasmonitor.core.modelo.Vaga;

/** O que uma rodada de monitoramento encontrou: as vagas e as fontes que falharam. */
public final class ResultadoMonitoramento {

    private final List<Vaga> vagas;
    private final Map<String, String> erros;

    public ResultadoMonitoramento(List<Vaga> vagas, Map<String, String> erros) {
        this.vagas = Collections.unmodifiableList(vagas);
        this.erros = Collections.unmodifiableMap(erros);
    }

    /** Vagas aprovadas pelos filtros, sem duplicadas. */
    public List<Vaga> getVagas() {
        return vagas;
    }

    /** Fontes que falharam → mensagem do erro. Uma fonte falhar não impede as outras. */
    public Map<String, String> getErros() {
        return erros;
    }
}
