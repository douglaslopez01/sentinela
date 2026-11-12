package br.com.vagasmonitor.web.monitor;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import br.com.vagasmonitor.web.config.PropriedadesVagas;
import br.com.vagasmonitor.web.dados.VagaRegistro;

/**
 * Manda um aviso no Telegram quando aparecem vagas novas (opcional).
 * Um site não consegue mandar notificação para o celular sozinho; o
 * Telegram resolve isso de graça.
 */
@Component
public class AvisoTelegram {

    private static final Logger LOG = LoggerFactory.getLogger(AvisoTelegram.class);
    private static final int MAX_LINHAS = 8;

    private final PropriedadesVagas props;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

    public AvisoTelegram(PropriedadesVagas props) {
        this.props = props;
    }

    public void avisar(List<VagaRegistro> novas) {
        if (novas.isEmpty() || !props.telegramConfigurado()) {
            return;
        }
        StringBuilder texto = new StringBuilder("🔔 ").append(novas.size())
                .append(novas.size() == 1 ? " vaga nova" : " vagas novas").append('\n');
        for (int i = 0; i < Math.min(MAX_LINHAS, novas.size()); i++) {
            VagaRegistro v = novas.get(i);
            texto.append("\n• ").append(v.getTitulo()).append(" — ").append(v.getEmpresa());
        }
        if (novas.size() > MAX_LINHAS) {
            texto.append("\n… e mais ").append(novas.size() - MAX_LINHAS);
        }
        enviar(texto.toString());
    }

    void enviar(String mensagem) {
        String corpo = "chat_id=" + codificar(props.telegramChatId())
                + "&disable_web_page_preview=true&text=" + codificar(mensagem);
        HttpRequest pedido = HttpRequest.newBuilder(
                        URI.create("https://api.telegram.org/bot" + props.telegramToken() + "/sendMessage"))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(corpo))
                .build();
        try {
            HttpResponse<Void> resposta = http.send(pedido, HttpResponse.BodyHandlers.discarding());
            if (resposta.statusCode() != 200) {
                LOG.warn("Telegram recusou o aviso (HTTP {}). Confira o token e o chat id.", resposta.statusCode());
            }
        } catch (Exception e) {
            LOG.warn("Não foi possível avisar no Telegram: {}", e.getMessage());
        }
    }

    private static String codificar(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
