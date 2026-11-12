package br.com.vagasmonitor.app.trabalho;

import android.content.Context;
import android.content.pm.ServiceInfo;
import android.os.Build;

import java.util.List;

import androidx.annotation.NonNull;
import androidx.work.ForegroundInfo;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import br.com.vagasmonitor.app.dados.Preferencias;
import br.com.vagasmonitor.app.dados.VagaEntity;
import br.com.vagasmonitor.app.dados.VagaRepositorio;
import br.com.vagasmonitor.core.config.ConfiguracaoPadrao;
import br.com.vagasmonitor.core.http.ClienteHttp;
import br.com.vagasmonitor.core.monitor.MonitorDeVagas;
import br.com.vagasmonitor.core.monitor.ResultadoMonitoramento;

/**
 * Tarefa executada pelo Android em segundo plano (mesmo com o app fechado):
 * busca as vagas, salva no banco e notifica as novas.
 */
public class MonitorWorker extends Worker {

    public MonitorWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        Preferencias prefs = new Preferencias(ctx);

        ResultadoMonitoramento resultado =
                new MonitorDeVagas(ConfiguracaoPadrao.fontes(new ClienteHttp())).executar();

        boolean tudoFalhou = resultado.getVagas().isEmpty() && !resultado.getErros().isEmpty();
        if (tudoFalhou && getRunAttemptCount() < 2) {
            return Result.retry(); // provavelmente sem internet; tenta de novo mais tarde
        }

        List<VagaEntity> novas = new VagaRepositorio(ctx).salvarResultado(resultado.getVagas());
        prefs.registrarBusca(System.currentTimeMillis(), resultado.getErros());

        if (!novas.isEmpty() && prefs.isNotificacoesAtivas()) {
            Notificador.notificarNovasVagas(ctx, novas);
        }
        return Result.success();
    }

    /**
     * Exigido para buscas prioritárias no Android 11 ou anterior, onde elas
     * rodam como serviço em primeiro plano e mostram esta notificação.
     */
    @NonNull
    @Override
    public ForegroundInfo getForegroundInfo() {
        Context ctx = getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return new ForegroundInfo(Notificador.ID_PROGRESSO, Notificador.progresso(ctx),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        }
        return new ForegroundInfo(Notificador.ID_PROGRESSO, Notificador.progresso(ctx));
    }
}
