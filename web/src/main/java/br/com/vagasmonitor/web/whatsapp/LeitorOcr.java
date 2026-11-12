package br.com.vagasmonitor.web.whatsapp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

import br.com.vagasmonitor.web.config.PropriedadesVagas;

/**
 * Lê o texto de uma imagem usando o Tesseract, programa de OCR gratuito
 * instalado no servidor (o script de instalação já cuida disso).
 */
@Component
public class LeitorOcr {

    private static final long TEMPO_MAXIMO_SEGUNDOS = 60;
    /** Português + inglês: cobre anúncios em português e cargos em inglês ("Developer"). */
    private static final String IDIOMAS = "por+eng";

    private final String comando;

    public LeitorOcr(PropriedadesVagas props) {
        this.comando = props.comandoTesseract();
    }

    /** O Tesseract está instalado e funcionando? (usado na página de Status) */
    public boolean disponivel() {
        try {
            Process p = new ProcessBuilder(comando, "--version")
                    .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            return p.waitFor(10, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** Lê o texto da imagem. Lança {@link IOException} se o Tesseract não estiver instalado ou falhar. */
    public String ler(Path imagem) throws IOException {
        Process processo = new ProcessBuilder(List.of(comando, imagem.toString(), "stdout", "-l", IDIOMAS))
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        try {
            byte[] saida = processo.getInputStream().readAllBytes();
            if (!processo.waitFor(TEMPO_MAXIMO_SEGUNDOS, TimeUnit.SECONDS)) {
                processo.destroyForcibly();
                throw new IOException("A leitura do print demorou demais");
            }
            if (processo.exitValue() != 0) {
                throw new IOException("O Tesseract não conseguiu ler o print (código " + processo.exitValue() + ")");
            }
            return new String(saida, StandardCharsets.UTF_8).trim();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            processo.destroyForcibly();
            throw new IOException("Leitura do print interrompida", e);
        }
    }
}
