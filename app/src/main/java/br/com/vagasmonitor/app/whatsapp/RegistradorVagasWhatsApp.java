package br.com.vagasmonitor.app.whatsapp;

import android.content.Context;
import android.net.Uri;

import java.io.IOException;
import java.util.UUID;

import br.com.vagasmonitor.app.dados.VagaEntity;
import br.com.vagasmonitor.app.dados.VagaRepositorio;
import br.com.vagasmonitor.app.trabalho.Notificador;
import br.com.vagasmonitor.core.filtro.DetectorDeVaga;
import br.com.vagasmonitor.core.util.Textos;

/**
 * Decide o que fazer com cada mensagem ou print e salva as vagas.
 * Todos os métodos são síncronos: chame fora da thread principal.
 */
public final class RegistradorVagasWhatsApp {

    /** Nome usado para itens compartilhados manualmente com o app. */
    static final String ORIGEM_COMPARTILHADO = "Compartilhado";

    private RegistradorVagasWhatsApp() { }

    /** Mensagem que chegou pela notificação de um grupo monitorado. */
    static void processar(Context context, MensagemDeGrupo m) {
        if (m.ehImagem) {
            // O print ainda está sendo baixado pelo WhatsApp: lê daqui a alguns segundos.
            PrintsWhatsAppWorker.agendar(context, m);
            return;
        }
        if (DetectorDeVaga.pareceVaga(m.texto)) {
            salvarENotificar(context, VagaEntity.doWhatsApp(idDoTexto(m.texto), m.grupo, m.remetente,
                    m.texto, null, horarioOuAgora(m.horario)));
        }
    }

    /**
     * Lê um print e salva se for vaga.
     *
     * @param sempreSalvar true quando o usuário mesmo escolheu o print (compartilhar)
     * @return a vaga salva, ou null se o print não parecia vaga / já existia
     */
    static VagaEntity processarPrint(Context context, Uri imagem, String grupo, String remetente,
                                     String legenda, long horario, boolean sempreSalvar) throws IOException {
        String lido = LeitorDeTexto.ler(context, imagem);
        String texto = (legenda == null || legenda.isEmpty()) ? lido : legenda + "\n\n" + lido;
        if (!sempreSalvar && !DetectorDeVaga.pareceVaga(texto)) {
            return null;
        }
        String id = lido.isEmpty() ? "WhatsApp:print:" + UUID.randomUUID() : "WhatsApp:print:" + resumo(lido);
        String copia = ArmazemDePrints.guardar(context, imagem);
        VagaEntity vaga = VagaEntity.doWhatsApp(id, grupo, remetente,
                texto.isEmpty() ? "(não foi possível ler texto neste print)" : texto, copia, horarioOuAgora(horario));
        if (!salvarENotificar(context, vaga, !sempreSalvar)) {
            //noinspection ResultOfMethodCallIgnored
            new java.io.File(copia).delete(); // o mesmo print já estava salvo
            return null;
        }
        return vaga;
    }

    /** Texto que o usuário compartilhou com o app: salva mesmo sem palavras de vaga. */
    static boolean salvarTextoCompartilhado(Context context, String texto) {
        VagaEntity vaga = VagaEntity.doWhatsApp(idDoTexto(texto), ORIGEM_COMPARTILHADO, "",
                texto, null, System.currentTimeMillis());
        return salvarENotificar(context, vaga, false);
    }

    private static boolean salvarENotificar(Context context, VagaEntity vaga) {
        return salvarENotificar(context, vaga, true);
    }

    private static boolean salvarENotificar(Context context, VagaEntity vaga, boolean notificar) {
        boolean nova = new VagaRepositorio(context).salvarDoWhatsApp(vaga);
        if (nova && notificar) {
            Notificador.notificarVagaWhatsApp(context, vaga);
        }
        return nova;
    }

    /** Mesmo texto (mesmo repostado por outra pessoa) = mesma vaga. */
    private static String idDoTexto(String texto) {
        return "WhatsApp:" + resumo(texto);
    }

    private static long horarioOuAgora(long horario) {
        return horario > 0 ? horario : System.currentTimeMillis();
    }

    /** "Impressão digital" curta do texto (a mesma usada pela versão site). */
    static String resumo(String texto) {
        return Textos.impressaoDigital(texto);
    }
}
