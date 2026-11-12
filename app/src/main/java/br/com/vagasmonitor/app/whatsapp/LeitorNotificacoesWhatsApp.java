package br.com.vagasmonitor.app.whatsapp;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import br.com.vagasmonitor.app.BuildConfig;
import br.com.vagasmonitor.app.dados.Preferencias;

/**
 * Serviço que o Android chama a cada notificação nova do celular.
 * Só olha as do WhatsApp, e só as dos grupos escolhidos pelo usuário.
 * Nada é enviado para fora do celular.
 * <p>
 * Precisa da permissão "Acesso a notificações", dada pelo usuário nas configurações.
 */
public class LeitorNotificacoesWhatsApp extends NotificationListenerService {

    private static final Set<String> PACOTES_WHATSAPP = new HashSet<>(Arrays.asList(
            "com.whatsapp",        // WhatsApp
            "com.whatsapp.w4b"));  // WhatsApp Business

    /** Na versão de teste também aceita notificações criadas pelo adb, para simular mensagens. */
    private static final String PACOTE_TESTE_ADB = "com.android.shell";

    private final ExecutorService trabalho = Executors.newSingleThreadExecutor();

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (!pacoteAceito(sbn.getPackageName())) {
            return;
        }
        Notification n = sbn.getNotification();
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) {
            return; // resumo "5 mensagens de 2 conversas": as mensagens vêm nas notificações individuais
        }
        List<String> grupos = new Preferencias(this).getGruposWhatsApp();
        if (grupos.isEmpty()) {
            return;
        }
        List<MensagemDeGrupo> mensagens = ExtratorDeMensagens.extrair(n, grupos);
        if (mensagens.isEmpty()) {
            return;
        }
        trabalho.execute(() -> {
            for (MensagemDeGrupo m : mensagens) {
                RegistradorVagasWhatsApp.processar(getApplicationContext(), m);
            }
        });
    }

    private static boolean pacoteAceito(String pacote) {
        return PACOTES_WHATSAPP.contains(pacote) || (BuildConfig.DEBUG && PACOTE_TESTE_ADB.equals(pacote));
    }

    @Override
    public void onDestroy() {
        trabalho.shutdown();
        super.onDestroy();
    }
}
