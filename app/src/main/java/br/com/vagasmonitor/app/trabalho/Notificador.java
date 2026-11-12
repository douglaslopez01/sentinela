package br.com.vagasmonitor.app.trabalho;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.Collections;
import java.util.List;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import br.com.vagasmonitor.app.R;
import br.com.vagasmonitor.app.dados.VagaEntity;
import br.com.vagasmonitor.app.ui.Aba;
import br.com.vagasmonitor.app.ui.MainActivity;
import br.com.vagasmonitor.core.modelo.Categoria;

/** Mostra as notificações "X vagas novas". */
public final class Notificador {

    private static final String CANAL = "vagas_novas";
    /** Avisos da busca nos sites e do WhatsApp têm ids diferentes para um não apagar o outro. */
    private static final int ID_SITES = 1;
    static final int ID_PROGRESSO = 2;
    private static final int ID_WHATSAPP = 3;
    private static final int MAX_LINHAS = 6;

    private Notificador() { }

    public static void criarCanal(Context context) {
        NotificationChannel canal = new NotificationChannel(CANAL,
                context.getString(R.string.canal_notificacao), NotificationManager.IMPORTANCE_DEFAULT);
        canal.setDescription(context.getString(R.string.canal_notificacao_descricao));
        context.getSystemService(NotificationManager.class).createNotificationChannel(canal);
    }

    /** Aviso das vagas novas encontradas nos sites. */
    public static void notificarNovasVagas(Context context, List<VagaEntity> novas) {
        int corumba = 0;
        int dev = 0;
        for (VagaEntity v : novas) {
            if (Categoria.CORUMBA.name().equals(v.categoria)) {
                corumba++;
            } else {
                dev++;
            }
        }
        String resumo = context.getString(R.string.notificacao_resumo, corumba, dev);
        Aba aba = corumba > 0 ? Aba.CORUMBA : Aba.DEV_REMOTO;
        mostrar(context, ID_SITES, novas, resumo, aba);
    }

    /** Aviso de uma vaga nova postada num grupo do WhatsApp. */
    public static void notificarVagaWhatsApp(Context context, VagaEntity vaga) {
        mostrar(context, ID_WHATSAPP, Collections.singletonList(vaga),
                context.getString(R.string.notificacao_whatsapp_resumo, vaga.empresa), Aba.WHATSAPP);
    }

    private static void mostrar(Context context, int id, List<VagaEntity> vagas, String resumo, Aba aba) {
        if (vagas.isEmpty() || !podeNotificar(context)) {
            return;
        }
        NotificationCompat.InboxStyle lista = new NotificationCompat.InboxStyle();
        for (int i = 0; i < Math.min(MAX_LINHAS, vagas.size()); i++) {
            lista.addLine(vagas.get(i).titulo + " — " + vagas.get(i).empresa);
        }
        if (vagas.size() > MAX_LINHAS) {
            lista.setSummaryText(context.getString(R.string.notificacao_mais, vagas.size() - MAX_LINHAS));
        }
        String titulo = context.getResources().getQuantityString(
                R.plurals.notificacao_titulo, vagas.size(), vagas.size());

        Intent abrir = MainActivity.abrirNaAba(context, aba);
        PendingIntent aoTocar = PendingIntent.getActivity(context, id, abrir,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder n = new NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.ic_notificacao)
                .setContentTitle(titulo)
                .setContentText(resumo)
                .setStyle(lista.setBigContentTitle(titulo))
                .setContentIntent(aoTocar)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        try {
            NotificationManagerCompat.from(context).notify(id, n.build());
        } catch (SecurityException semPermissao) {
            // O usuário negou a permissão de notificações: as vagas continuam visíveis no app.
        }
    }

    /** Notificação discreta "Buscando vagas…" (só aparece em Android 11 ou anterior). */
    static Notification progresso(Context context) {
        return new NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.ic_notificacao)
                .setContentTitle(context.getString(R.string.notificacao_buscando))
                .setProgress(0, 0, true)
                .setOngoing(true)
                .setSilent(true)
                .build();
    }

    private static boolean podeNotificar(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }
}
