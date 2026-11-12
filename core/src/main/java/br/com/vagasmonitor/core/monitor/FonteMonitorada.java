package br.com.vagasmonitor.core.monitor;

import br.com.vagasmonitor.core.filtro.FiltroVaga;
import br.com.vagasmonitor.core.fonte.FonteDeVagas;

/** Uma fonte de vagas e o filtro que decide quais vagas dela interessam. */
public final class FonteMonitorada {

    private final FonteDeVagas fonte;
    private final FiltroVaga filtro;

    public FonteMonitorada(FonteDeVagas fonte, FiltroVaga filtro) {
        this.fonte = fonte;
        this.filtro = filtro;
    }

    public FonteDeVagas getFonte() {
        return fonte;
    }

    public FiltroVaga getFiltro() {
        return filtro;
    }
}
