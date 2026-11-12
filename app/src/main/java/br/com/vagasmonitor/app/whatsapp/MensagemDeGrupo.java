package br.com.vagasmonitor.app.whatsapp;

import android.net.Uri;

/** Uma mensagem lida da notificação do WhatsApp. */
final class MensagemDeGrupo {

    final String grupo;
    final String remetente;
    /** Texto da mensagem; em fotos, a legenda (pode ser vazia). */
    final String texto;
    final long horario;
    final boolean ehImagem;
    /** Endereço da imagem quando o WhatsApp o informa na notificação (geralmente null). */
    final Uri imagem;

    MensagemDeGrupo(String grupo, String remetente, String texto, long horario, boolean ehImagem, Uri imagem) {
        this.grupo = grupo;
        this.remetente = remetente;
        this.texto = texto == null ? "" : texto;
        this.horario = horario;
        this.ehImagem = ehImagem;
        this.imagem = imagem;
    }
}
