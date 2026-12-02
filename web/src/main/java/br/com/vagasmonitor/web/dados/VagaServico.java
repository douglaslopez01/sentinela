package br.com.vagasmonitor.web.dados;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.vagasmonitor.core.filtro.Filtros;
import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Vaga;
import br.com.vagasmonitor.web.config.PropriedadesVagas;

/** Regras para guardar, listar e limpar vagas no banco do servidor. */
@Service
public class VagaServico {

    /** Vaga de site que sumiu da fonte há mais que isso é considerada encerrada. */
    private static final Duration PRAZO_ENCERRADA = Duration.ofDays(3);
    /** Vagas do WhatsApp (que não "somem" da fonte) ficam este tempo. */
    private static final Duration PRAZO_WHATSAPP = Duration.ofDays(30);

    private final VagaRegistroRepository repositorio;
    private final PropriedadesVagas props;

    public VagaServico(VagaRegistroRepository repositorio, PropriedadesVagas props) {
        this.repositorio = repositorio;
        this.props = props;
    }

    // ----- leitura -----

    @Transactional(readOnly = true)
    public List<VagaRegistro> listar(Categoria categoria) {
        return repositorio.listarPorCategoria(categoria.name());
    }

    @Transactional(readOnly = true)
    public List<VagaRegistro> favoritas() {
        return repositorio.listarFavoritas();
    }

    @Transactional(readOnly = true)
    public long contarNovas(Categoria categoria) {
        return repositorio.countByCategoriaAndNovaTrueAndCandidatadaFalse(categoria.name());
    }

    @Transactional(readOnly = true)
    public Optional<VagaRegistro> buscar(String id) {
        return repositorio.findById(id);
    }

    // ----- ações do usuário -----

    @Transactional
    public void alternarFavorita(String id) {
        repositorio.findById(id).ifPresent(v -> v.setFavorita(!v.isFavorita()));
    }

    /** Vagas em que o usuário já se candidatou, da mais recente para a mais antiga. */
    @Transactional(readOnly = true)
    public List<VagaRegistro> candidatadas() {
        return repositorio.listarCandidatadas();
    }

    /**
     * Marca (ou desmarca) "já me candidatei".
     * @return o novo estado: true = foi para Candidaturas; vazio se a vaga não existe
     */
    @Transactional
    public Optional<Boolean> alternarCandidatura(String id) {
        return repositorio.findById(id).map(v -> {
            v.setCandidatada(!v.isCandidatada(), System.currentTimeMillis());
            return v.isCandidatada();
        });
    }

    @Transactional
    public void marcarVista(String id) {
        repositorio.findById(id).ifPresent(v -> v.setNova(false));
    }

    @Transactional
    public void marcarCategoriaVista(Categoria categoria) {
        repositorio.marcarCategoriaVista(categoria.name());
    }

    /** Apaga todas as vagas da aba WhatsApp e os prints (inclusive favoritas; as candidatadas ficam). */
    @Transactional
    public int apagarTudoDoWhatsApp() {
        apagarArquivos(repositorio.todasImagensWhatsApp());
        return repositorio.removerTodasWhatsApp();
    }

    // ----- gravação -----

    /** Guarda o resultado de uma busca e devolve só as vagas que ainda não existiam. */
    @Transactional
    public List<VagaRegistro> salvarResultado(List<Vaga> encontradas) {
        long agora = System.currentTimeMillis();
        Set<String> existentes = new HashSet<>(repositorio.listarIds());
        List<VagaRegistro> novas = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (Vaga v : encontradas) {
            ids.add(v.getId());
            if (existentes.add(v.getId())) {
                novas.add(VagaRegistro.de(v, agora));
            }
        }
        repositorio.saveAll(novas);
        if (!ids.isEmpty()) {
            repositorio.marcarAindaPublicadas(ids, agora);
        }
        repositorio.removerEncerradas(agora - PRAZO_ENCERRADA.toMillis());
        removerForaDoPerfilDev();
        long limiteWhatsApp = agora - PRAZO_WHATSAPP.toMillis();
        apagarArquivos(repositorio.imagensWhatsAppAntigas(limiteWhatsApp));
        repositorio.removerWhatsAppAntigas(limiteWhatsApp);
        return novas;
    }

    /**
     * Tira do painel Dev as vagas que não passam mais no filtro (ex.: salvas antes de ele
     * ficar mais rígido). As favoritas nunca são apagadas.
     */
    private void removerForaDoPerfilDev() {
        long agora = System.currentTimeMillis();
        List<VagaRegistro> fora = repositorio.listarPorCategoria(Categoria.DEV_REMOTO.name()).stream()
                .filter(v -> !v.isFavorita())
                .filter(v -> !Filtros.perfilDev(v.getTitulo(), "LinkedIn".equals(v.getFonte()))
                        || !Filtros.publicacaoRecente(v.getPublicadaEm(), agora, Filtros.diasMaximos(v.getFonte())))
                .toList();
        repositorio.deleteAll(fora);
    }

    /** @return true se era nova; false se a mesma vaga já estava salva */
    @Transactional
    public boolean salvarDoWhatsApp(VagaRegistro vaga) {
        if (repositorio.existsById(vaga.getId())) {
            return false;
        }
        repositorio.save(vaga);
        return true;
    }

    private void apagarArquivos(List<String> nomes) {
        for (String nome : nomes) {
            try {
                Files.deleteIfExists(arquivoDoPrint(nome));
            } catch (IOException | IllegalArgumentException ignorado) {
                // arquivo já não existe ou nome inválido: nada a fazer
            }
        }
    }

    /** Caminho do print, garantindo que o nome não "escape" da pasta de prints. */
    public Path arquivoDoPrint(String nome) {
        Path pasta = props.pastaPrints().toAbsolutePath().normalize();
        Path arquivo = pasta.resolve(nome).normalize();
        if (!arquivo.getParent().equals(pasta)) {
            throw new IllegalArgumentException("Nome de arquivo inválido");
        }
        return arquivo;
    }
}
