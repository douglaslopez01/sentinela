package br.com.vagasmonitor.web.tela;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import br.com.vagasmonitor.web.config.PropriedadesVagas;
import br.com.vagasmonitor.web.dados.VagaServico;
import br.com.vagasmonitor.web.monitor.MonitorAgendado;

/** Informações que aparecem no topo de todas as páginas (abas, contador de novas, última busca). */
@ControllerAdvice
public class DadosComuns {

    /** Aba com o número de vagas novas, para o selo vermelho. */
    public record AbaComContador(String caminho, String titulo, long novas) { }

    private final VagaServico vagas;
    private final MonitorAgendado monitor;
    private final Formatos fmt;
    private final PropriedadesVagas props;

    public DadosComuns(VagaServico vagas, MonitorAgendado monitor, Formatos fmt, PropriedadesVagas props) {
        this.vagas = vagas;
        this.monitor = monitor;
        this.fmt = fmt;
        this.props = props;
    }

    @ModelAttribute
    public void preencher(Model model, Principal usuario) {
        if (usuario == null && !props.semLogin()) {
            return; // tela de login: não mostra nenhum dado
        }
        model.addAttribute("comLogin", !props.semLogin());
        List<AbaComContador> abas = new ArrayList<>();
        for (Aba aba : Aba.values()) {
            long novas = aba.getCategoria() == null ? 0 : vagas.contarNovas(aba.getCategoria());
            abas.add(new AbaComContador(aba.getCaminho(), aba.getTitulo(), novas));
        }
        model.addAttribute("abas", abas);
        model.addAttribute("buscando", monitor.isBuscando());
        model.addAttribute("ultimaBusca", fmt.dataHora(monitor.getUltimaBusca()));
    }
}
