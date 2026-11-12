package br.com.vagasmonitor.app.whatsapp;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;

import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

/** Verifica e abre as permissões que o monitor de WhatsApp precisa. */
public final class PermissoesWhatsApp {

    private PermissoesWhatsApp() { }

    /** O usuário ligou "Acesso a notificações" para o app? */
    public static boolean temAcessoNotificacoes(Context context) {
        return NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.getPackageName());
    }

    /** Permissão de leitura de fotos certa para a versão do Android. */
    public static String permissaoFotos() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    public static boolean temAcessoFotos(Context context) {
        return ContextCompat.checkSelfPermission(context, permissaoFotos()) == PackageManager.PERMISSION_GRANTED;
    }

    /** Abre a tela do Android onde se liga o "Acesso a notificações" (direto no app, quando possível). */
    public static Intent telaAcessoNotificacoes(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                            new ComponentName(context, LeitorNotificacoesWhatsApp.class).flattenToString());
        }
        return new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
    }

    /** Tela "Informações do app", onde fica "Permitir configurações restritas" (Android 13+). */
    public static Intent telaInfoDoApp(Context context) {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.fromParts("package", context.getPackageName(), null));
    }

    /** Abre o WhatsApp (normal ou Business). null se nenhum estiver instalado. */
    public static Intent abrirWhatsApp(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent i = pm.getLaunchIntentForPackage("com.whatsapp");
        return i != null ? i : pm.getLaunchIntentForPackage("com.whatsapp.w4b");
    }
}
