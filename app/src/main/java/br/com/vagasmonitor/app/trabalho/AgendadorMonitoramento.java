package br.com.vagasmonitor.app.trabalho;

import android.content.Context;

import java.util.List;
import java.util.concurrent.TimeUnit;

import androidx.lifecycle.LiveData;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.OutOfQuotaPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

/** Agenda quando o {@link MonitorWorker} roda, usando o WorkManager do Android. */
public final class AgendadorMonitoramento {

    private static final String BUSCA_PERIODICA = "busca_periodica";
    private static final String BUSCA_AGORA = "busca_agora";

    private AgendadorMonitoramento() { }

    /**
     * Busca automática a cada N horas, só com internet. Substitui o agendamento anterior.
     * A primeira rodada automática só acontece depois de N horas: assim ela não
     * coincide com a busca imediata feita quando o app é aberto pela primeira vez.
     */
    public static void agendarPeriodico(Context context, int horas) {
        PeriodicWorkRequest pedido = new PeriodicWorkRequest.Builder(MonitorWorker.class, horas, TimeUnit.HOURS)
                .setInitialDelay(horas, TimeUnit.HOURS)
                .setConstraints(comInternet())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build();
        WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(BUSCA_PERIODICA, ExistingPeriodicWorkPolicy.UPDATE, pedido);
    }

    /**
     * Busca imediata (botão "Atualizar" ou puxar a lista para baixo).
     * É "prioritária" (expedited): sem isso o Android 14+ pode adiar a busca por minutos.
     */
    public static void buscarAgora(Context context) {
        OneTimeWorkRequest pedido = new OneTimeWorkRequest.Builder(MonitorWorker.class)
                .setConstraints(comInternet())
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(BUSCA_AGORA, ExistingWorkPolicy.KEEP, pedido);
    }

    /** Permite à tela mostrar o indicador "carregando" enquanto a busca imediata roda. */
    public static LiveData<List<WorkInfo>> acompanharBuscaAgora(Context context) {
        return WorkManager.getInstance(context).getWorkInfosForUniqueWorkLiveData(BUSCA_AGORA);
    }

    public static boolean estaBuscando(List<WorkInfo> infos) {
        if (infos == null) {
            return false;
        }
        for (WorkInfo info : infos) {
            if (info.getState() == WorkInfo.State.RUNNING || info.getState() == WorkInfo.State.ENQUEUED) {
                return true;
            }
        }
        return false;
    }

    private static Constraints comInternet() {
        return new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
    }
}
