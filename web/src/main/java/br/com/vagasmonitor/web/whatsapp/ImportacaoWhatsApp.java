package br.com.vagasmonitor.web.whatsapp;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import br.com.vagasmonitor.core.util.Textos;
import br.com.vagasmonitor.web.config.PropriedadesVagas;
import br.com.vagasmonitor.web.dados.VagaRegistro;
import br.com.vagasmonitor.web.dados.VagaServico;

/** Recebe prints e textos de vagas do WhatsApp enviados pela página. */
@Service
public class ImportacaoWhatsApp {

    private static final Logger LOG = LoggerFactory.getLogger(ImportacaoWhatsApp.class);
    private static final int MAX_TEXTO = 20_000;

    /** Resultado mostrado ao usuário depois do envio. */
    public enum Resultado {
        SALVA("Vaga salva na aba WhatsApp."),
        SALVA_SEM_LEITURA("Print salvo, mas não foi possível ler o texto dele."),
        JA_EXISTIA("Essa vaga já estava salva."),
        ARQUIVO_INVALIDO("Envie uma imagem JPG, PNG ou WEBP."),
        TEXTO_VAZIO("Cole o texto da vaga antes de enviar.");

        private final String mensagem;

        Resultado(String mensagem) {
            this.mensagem = mensagem;
        }

        public String getMensagem() {
            return mensagem;
        }

        public boolean sucesso() {
            return this == SALVA || this == SALVA_SEM_LEITURA;
        }
    }

    private final VagaServico vagas;
    private final LeitorOcr ocr;
    private final PropriedadesVagas props;

    public ImportacaoWhatsApp(VagaServico vagas, LeitorOcr ocr, PropriedadesVagas props) {
        this.vagas = vagas;
        this.ocr = ocr;
        this.props = props;
    }

    /** Guarda o print, lê o texto dele e salva como vaga. */
    public Resultado importarPrint(MultipartFile arquivo, String origem) throws IOException {
        if (arquivo == null || arquivo.isEmpty()) {
            return Resultado.ARQUIVO_INVALIDO;
        }
        String extensao;
        try (InputStream in = arquivo.getInputStream()) {
            extensao = extensaoPelaAssinatura(in.readNBytes(12));
        }
        if (extensao == null) {
            return Resultado.ARQUIVO_INVALIDO; // não é imagem de verdade, mesmo que o nome diga que é
        }

        Files.createDirectories(props.pastaPrints());
        String nome = UUID.randomUUID() + extensao;
        Path destino = vagas.arquivoDoPrint(nome);
        try (InputStream in = arquivo.getInputStream()) {
            Files.copy(in, destino);
        }

        String lido;
        try {
            lido = ocr.ler(destino);
        } catch (IOException e) {
            LOG.warn("OCR indisponível: {}", e.getMessage());
            lido = "";
        }
        String id = lido.isEmpty() ? "WhatsApp:print:" + UUID.randomUUID() : "WhatsApp:print:" + Textos.impressaoDigital(lido);
        String texto = lido.isEmpty() ? "(não foi possível ler o texto deste print)" : lido;

        if (!vagas.salvarDoWhatsApp(VagaRegistro.doWhatsApp(id, origemOuPadrao(origem), texto, nome,
                System.currentTimeMillis()))) {
            Files.deleteIfExists(destino);
            return Resultado.JA_EXISTIA;
        }
        return lido.isEmpty() ? Resultado.SALVA_SEM_LEITURA : Resultado.SALVA;
    }

    /** Salva um texto de vaga colado na página. */
    public Resultado importarTexto(String texto, String origem) {
        if (texto == null || texto.isBlank()) {
            return Resultado.TEXTO_VAZIO;
        }
        String limpo = texto.strip();
        if (limpo.length() > MAX_TEXTO) {
            limpo = limpo.substring(0, MAX_TEXTO);
        }
        VagaRegistro vaga = VagaRegistro.doWhatsApp("WhatsApp:" + Textos.impressaoDigital(limpo),
                origemOuPadrao(origem), limpo, null, System.currentTimeMillis());
        return vagas.salvarDoWhatsApp(vaga) ? Resultado.SALVA : Resultado.JA_EXISTIA;
    }

    private static String origemOuPadrao(String origem) {
        if (origem == null || origem.isBlank()) {
            return "Grupo do WhatsApp";
        }
        String o = origem.strip();
        return o.length() > 80 ? o.substring(0, 80) : o;
    }

    /** Confere os primeiros bytes do arquivo para saber se é mesmo JPG, PNG ou WEBP. */
    static String extensaoPelaAssinatura(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return ".jpg";
        }
        if (b.length >= 8 && Arrays.equals(Arrays.copyOf(b, 8),
                new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'})) {
            return ".png";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return ".webp";
        }
        return null;
    }
}
