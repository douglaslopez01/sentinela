package br.com.vagasmonitor.app.whatsapp;

import android.app.Notification;
import android.net.Uri;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.List;

import androidx.core.app.NotificationCompat;

import br.com.vagasmonitor.core.util.Textos;

/**
 * Tira grupo, remetente e texto de uma notificação do WhatsApp.
 * <p>
 * O WhatsApp usa o estilo "conversa" do Android (MessagingStyle): o título
 * da conversa é o nome do grupo e cada mensagem traz quem enviou.
 */
final class ExtratorDeMensagens {

    private ExtratorDeMensagens() { }

    /**
     * @param gruposMonitorados nomes digitados pelo usuário (comparação sem acento/maiúsculas)
     * @return mensagens dos grupos monitorados (vazio se a notificação for de outra conversa)
     */
    static List<MensagemDeGrupo> extrair(Notification notificacao, List<String> gruposMonitorados) {
        List<MensagemDeGrupo> mensagens = new ArrayList<>();
        NotificationCompat.MessagingStyle conversa =
                NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notificacao);
        Bundle extras = notificacao.extras;

        if (conversa != null) {
            CharSequence titulo = conversa.getConversationTitle();
            if (titulo == null) {
                titulo = extras.getCharSequence(Notification.EXTRA_TITLE);
            }
            String grupo = grupoMonitorado(titulo, gruposMonitorados);
            if (grupo == null) {
                return mensagens;
            }
            for (NotificationCompat.MessagingStyle.Message m : conversa.getMessages()) {
                String remetente = m.getPerson() == null || m.getPerson().getName() == null
                        ? "" : m.getPerson().getName().toString();
                String mime = m.getDataMimeType();
                Uri dados = mime != null && mime.startsWith("image/") ? m.getDataUri() : null;
                mensagens.add(criar(grupo, remetente, texto(m.getText()), m.getTimestamp(), dados));
            }
            return mensagens;
        }

        // Formato antigo: título = grupo (às vezes "Fulano @ Grupo"), texto = "Fulano: mensagem".
        String grupo = grupoMonitorado(extras.getCharSequence(Notification.EXTRA_TITLE), gruposMonitorados);
        if (grupo == null) {
            return mensagens;
        }
        CharSequence corpo = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        if (corpo == null) {
            corpo = extras.getCharSequence(Notification.EXTRA_TEXT);
        }
        String texto = texto(corpo);
        String remetente = "";
        int doisPontos = texto.indexOf(": ");
        if (doisPontos > 0 && doisPontos < 40) {
            remetente = texto.substring(0, doisPontos);
            texto = texto.substring(doisPontos + 2);
        }
        mensagens.add(criar(grupo, remetente, texto, notificacao.when, null));
        return mensagens;
    }

    private static MensagemDeGrupo criar(String grupo, String remetente, String texto, long horario, Uri imagem) {
        boolean ehImagem = imagem != null || ehAvisoDeFoto(texto);
        String legenda = ehImagem ? semAvisoDeFoto(texto) : texto;
        return new MensagemDeGrupo(grupo, remetente, legenda, horario, ehImagem, imagem);
    }

    /** O WhatsApp mostra fotos como "📷 Foto" ou "📷 legenda da foto". */
    static boolean ehAvisoDeFoto(String texto) {
        String t = Textos.normalizar(texto);
        return texto.startsWith("📷") || t.equals("foto") || t.equals("photo")
                || t.equals("imagem") || t.equals("image");
    }

    static String semAvisoDeFoto(String texto) {
        String t = texto.replace("📷", "").trim();
        String n = Textos.normalizar(t);
        return n.equals("foto") || n.equals("photo") || n.equals("imagem") || n.equals("image") ? "" : t;
    }

    /** Devolve o nome do grupo como o usuário digitou, ou null se não for um grupo monitorado. */
    static String grupoMonitorado(CharSequence tituloNotificacao, List<String> grupos) {
        String titulo = Textos.normalizar(tituloNotificacao == null ? "" : tituloNotificacao.toString());
        if (titulo.isEmpty()) {
            return null;
        }
        for (String grupo : grupos) {
            String g = Textos.normalizar(grupo);
            if (!g.isEmpty() && titulo.contains(g)) {
                return grupo.trim();
            }
        }
        return null;
    }

    private static String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
