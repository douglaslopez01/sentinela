package br.com.vagasmonitor.web.monitor;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.com.vagasmonitor.core.config.ConfiguracaoPadrao;
import br.com.vagasmonitor.core.http.ClienteHttp;
import br.com.vagasmonitor.core.monitor.MonitorDeVagas;
import br.com.vagasmonitor.core.monitor.ResultadoMonitoramento;
import br.com.vagasmonitor.web.dados.VagaRegistro;
import br.com.vagasmonitor.web.dados.VagaServico;

/**
 * Busca as vagas sozinho de tempos em tempos (e quando o usuário clica em
 * "Atualizar"). Usa exatamente as mesmas fontes e filtros do app Android.
 */
@Component
public class MonitorAgendado {

    private static final Logger LOG = LoggerFactory.getLogger(MonitorAgendado.class);

    private final VagaServico vagas;
    private final AvisoTelegram telegram;
    private final AtomicBoolean buscando = new AtomicBoolean(false);

    private volatile Instant ultimaBusca;
    private volatile Map<String, String> ultimosErros = Map.of();
    private volatile int ultimasNovas;

    public MonitorAgendado(VagaServico vagas, AvisoTelegram telegram) {
        this.vagas = vagas;
        this.telegram = telegram;
    }

    /** Roda 30 s depois de ligar o servidor e depois a cada N horas (VAGAS_INTERVALO_HORAS). */
    @Scheduled(initialDelayString = "PT30S", fixedDelayString = "PT${vagas.intervalo-horas:2}H")
    public void buscaAgendada() {
        buscar();
    }

    /** Busca imediata em segundo plano (botão "Atualizar"). Ignora se já houver uma em andamento. */
    public void buscarEmSegundoPlano() {
        if (!buscando.get()) {
            Thread.ofVirtual().name("busca-manual").start(this::buscar);
        }
    }

    void buscar() {
        if (!buscando.compareAndSet(false, true)) {
            return;
        }
        try {
            LOG.info("Buscando vagas…");
            ResultadoMonitoramento resultado =
                    new MonitorDeVagas(ConfiguracaoPadrao.fontes(new ClienteHttp())).executar();
            List<VagaRegistro> novas = vagas.salvarResultado(resultado.getVagas());
            ultimaBusca = Instant.now();
            ultimosErros = resultado.getErros();
            ultimasNovas = novas.size();
            LOG.info("Busca concluída: {} encontradas, {} novas, {} fontes com erro",
                    resultado.getVagas().size(), novas.size(), resultado.getErros().size());
            telegram.avisar(novas);
        } catch (RuntimeException e) {
            LOG.error("Falha na busca de vagas", e);
        } finally {
            buscando.set(false);
        }
    }

    public boolean isBuscando() { return buscando.get(); }
    public Instant getUltimaBusca() { return ultimaBusca; }
    public Map<String, String> getUltimosErros() { return ultimosErros; }
    public int getUltimasNovas() { return ultimasNovas; }
}
