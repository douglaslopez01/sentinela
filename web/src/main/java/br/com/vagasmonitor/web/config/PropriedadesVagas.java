package br.com.vagasmonitor.web.config;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configurações do site, lidas de variáveis de ambiente no servidor
 * (arquivo /etc/vagas-monitor.env) ou do application.properties.
 *
 * @param usuario          nome de usuário do login (VAGAS_USUARIO)
 * @param senha            senha do login, mínimo 10 caracteres (VAGAS_SENHA)
 * @param intervaloHoras   de quantas em quantas horas buscar vagas (VAGAS_INTERVALO_HORAS)
 * @param pastaDados       onde ficam o banco e os prints (VAGAS_PASTA_DADOS)
 * @param comandoTesseract programa que lê texto de imagens (VAGAS_COMANDO_TESSERACT)
 * @param telegramToken    opcional: token do bot do Telegram para avisos (VAGAS_TELEGRAM_TOKEN)
 * @param telegramChatId   opcional: seu chat id no Telegram (VAGAS_TELEGRAM_CHAT_ID)
 * @param semLogin         true = sem tela de login (VAGAS_SEM_LOGIN). Só é aceito quando o site
 *                         escuta apenas o próprio PC (127.0.0.1); veja {@link SegurancaConfig}.
 */
@ConfigurationProperties(prefix = "vagas")
public record PropriedadesVagas(
        String usuario,
        String senha,
        int intervaloHoras,
        Path pastaDados,
        String comandoTesseract,
        String telegramToken,
        String telegramChatId,
        boolean semLogin) {

    public static final int SENHA_MINIMA = 10;

    public PropriedadesVagas {
        if (!semLogin) {
            if (usuario == null || usuario.isBlank()) {
                throw new IllegalStateException("Defina o usuário do login em VAGAS_USUARIO");
            }
            if (senha == null || senha.length() < SENHA_MINIMA) {
                throw new IllegalStateException(
                        "Defina uma senha com pelo menos " + SENHA_MINIMA + " caracteres em VAGAS_SENHA");
            }
        }
        if (intervaloHoras < 1) {
            intervaloHoras = 2;
        }
        if (comandoTesseract == null || comandoTesseract.isBlank()) {
            comandoTesseract = "tesseract";
        }
    }

    public boolean telegramConfigurado() {
        return telegramToken != null && !telegramToken.isBlank()
                && telegramChatId != null && !telegramChatId.isBlank();
    }

    public Path pastaPrints() {
        return pastaDados.resolve("prints");
    }
}
