package br.com.vagasmonitor.web.tela;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.com.vagasmonitor.core.config.SiteExterno;
import br.com.vagasmonitor.core.config.SitesExternos;
import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.web.config.PropriedadesVagas;
import br.com.vagasmonitor.web.dados.VagaRegistro;
import br.com.vagasmonitor.web.dados.VagaServico;
import br.com.vagasmonitor.web.monitor.MonitorAgendado;
import br.com.vagasmonitor.web.whatsapp.ImportacaoWhatsApp;
import br.com.vagasmonitor.web.whatsapp.LeitorOcr;

/** Todas as páginas do site. Cada método = um endereço. */
@Controller
public class PaginasController {

    private final VagaServico vagas;
    private final MonitorAgendado monitor;
    private final ImportacaoWhatsApp whatsapp;
    private final LeitorOcr ocr;
    private final PropriedadesVagas props;

    public PaginasController(VagaServico vagas, MonitorAgendado monitor, ImportacaoWhatsApp whatsapp,
                             LeitorOcr ocr, PropriedadesVagas props) {
        this.vagas = vagas;
        this.monitor = monitor;
        this.whatsapp = whatsapp;
        this.ocr = ocr;
        this.props = props;
    }

    @GetMapping("/entrar")
    public String entrar() {
        return props.semLogin() ? "redirect:/" : "entrar";
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/vagas/corumba";
    }

    @GetMapping("/vagas/{caminho}")
    public String vagas(@PathVariable String caminho, Model model) {
        Aba aba = Aba.pelo(caminho).orElse(Aba.CORUMBA);
        List<VagaRegistro> lista = switch (aba) {
            case FAVORITAS -> vagas.favoritas();
            case CANDIDATURAS -> vagas.candidatadas();
            default -> vagas.listar(aba.getCategoria());
        };
        if (aba == Aba.DEV) {
            // Java é a tecnologia principal: essas vagas aparecem primeiro (mantendo a ordem por data).
            lista = new ArrayList<>(lista);
            lista.sort(Comparator.comparing(v -> !v.isJava()));
        }
        // A lista já foi lida com o selo "NOVA"; a partir da próxima visita elas aparecem como vistas.
        if (aba.getCategoria() != null) {
            vagas.marcarCategoriaVista(aba.getCategoria());
        }
        model.addAttribute("aba", aba);
        model.addAttribute("vagas", lista);
        model.addAttribute("totalNovas", lista.stream().filter(VagaRegistro::isNova).count());
        model.addAttribute("totalRemotas", lista.stream().filter(v -> "remoto".equals(v.getModalidadeChave())).count());
        model.addAttribute("totalJava", lista.stream().filter(VagaRegistro::isJava).count());
        model.addAttribute("totalJunior", lista.stream().filter(v -> "junior".equals(v.getNivel())).count());
        model.addAttribute("totalEstagio", lista.stream().filter(v -> "estagio".equals(v.getNivel())).count());
        return "vagas";
    }

    @PostMapping("/favorita")
    public String favorita(@RequestParam String id, @RequestParam(defaultValue = "corumba") String voltar) {
        vagas.alternarFavorita(id);
        // Volta para o mesmo cartão, em vez do topo da página.
        String ancora = vagas.buscar(id).map(v -> "#" + v.getAncora()).orElse("");
        return "redirect:/vagas/" + Aba.pelo(voltar).orElse(Aba.CORUMBA).getCaminho() + ancora;
    }

    /** "Já me candidatei": tira a vaga da busca e guarda na aba Candidaturas (ou desfaz). */
    @PostMapping("/candidatura")
    public String candidatura(@RequestParam String id, @RequestParam(defaultValue = "corumba") String voltar,
                              RedirectAttributes flash) {
        vagas.alternarCandidatura(id).ifPresent(candidatada -> flash.addFlashAttribute("mensagem", candidatada
                ? "Vaga movida para a aba Candidaturas. Boa sorte!"
                : "Pronto, a vaga voltou para a busca."));
        return "redirect:/vagas/" + Aba.pelo(voltar).orElse(Aba.CORUMBA).getCaminho();
    }

    @PostMapping("/buscar")
    public String buscar(RedirectAttributes flash) {
        monitor.buscarEmSegundoPlano();
        flash.addFlashAttribute("mensagem", "Busca iniciada. Pode levar alguns minutos; a página se atualiza sozinha.");
        return "redirect:/vagas/corumba";
    }

    // ----- WhatsApp -----

    @PostMapping("/whatsapp/print")
    public String enviarPrint(@RequestParam("arquivo") MultipartFile arquivo,
                              @RequestParam(defaultValue = "") String origem,
                              RedirectAttributes flash) throws IOException {
        flash.addFlashAttribute("mensagem", whatsapp.importarPrint(arquivo, origem).getMensagem());
        return "redirect:/vagas/whatsapp";
    }

    @PostMapping("/whatsapp/texto")
    public String enviarTexto(@RequestParam(defaultValue = "") String texto,
                              @RequestParam(defaultValue = "") String origem,
                              RedirectAttributes flash) {
        flash.addFlashAttribute("mensagem", whatsapp.importarTexto(texto, origem).getMensagem());
        return "redirect:/vagas/whatsapp";
    }

    @PostMapping("/whatsapp/apagar")
    public String apagarWhatsApp(RedirectAttributes flash) {
        int apagadas = vagas.apagarTudoDoWhatsApp();
        flash.addFlashAttribute("mensagem", apagadas + " vaga(s) do WhatsApp apagada(s), com os prints.");
        return "redirect:/vagas/whatsapp";
    }

    /** Mostra o print de uma vaga do WhatsApp (só para quem está logado). */
    @GetMapping("/print")
    public ResponseEntity<byte[]> print(@RequestParam String id) throws IOException {
        VagaRegistro vaga = vagas.buscar(id).orElse(null);
        if (vaga == null || vaga.getImagem() == null) {
            return ResponseEntity.notFound().build();
        }
        Path arquivo = vagas.arquivoDoPrint(vaga.getImagem());
        if (!Files.exists(arquivo)) {
            return ResponseEntity.notFound().build();
        }
        MediaType tipo = vaga.getImagem().endsWith(".png") ? MediaType.IMAGE_PNG
                : vaga.getImagem().endsWith(".webp") ? MediaType.parseMediaType("image/webp")
                : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .contentType(tipo)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate())
                .body(Files.readAllBytes(arquivo));
    }

    // ----- outras páginas -----

    @GetMapping("/sites")
    public String sites(Model model) {
        Map<String, List<SiteExterno>> porCategoria = new LinkedHashMap<>();
        for (Categoria c : new Categoria[] {Categoria.CORUMBA, Categoria.DEV_REMOTO}) {
            porCategoria.put(c.getDescricao(),
                    SitesExternos.todos().stream().filter(s -> s.getCategoria() == c).toList());
        }
        model.addAttribute("grupos", porCategoria);
        return "sites";
    }

    @GetMapping("/status")
    public String status(Model model) {
        model.addAttribute("erros", monitor.getUltimosErros());
        model.addAttribute("ultimasNovas", monitor.getUltimasNovas());
        model.addAttribute("intervaloHoras", props.intervaloHoras());
        model.addAttribute("telegram", props.telegramConfigurado());
        model.addAttribute("ocr", ocr.disponivel());
        return "status";
    }
}
