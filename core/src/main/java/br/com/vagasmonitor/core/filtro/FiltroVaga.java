package br.com.vagasmonitor.core.filtro;

import br.com.vagasmonitor.core.modelo.Vaga;

/** Regra que decide se uma vaga interessa ou não. Filtros podem ser combinados com {@link #e}. */
@FunctionalInterface
public interface FiltroVaga {

    boolean aceita(Vaga vaga);

    /** Aceita somente se este filtro E o outro aceitarem. */
    default FiltroVaga e(FiltroVaga outro) {
        return vaga -> aceita(vaga) && outro.aceita(vaga);
    }

    /** Filtro que aceita tudo. */
    static FiltroVaga todas() {
        return vaga -> true;
    }
}
