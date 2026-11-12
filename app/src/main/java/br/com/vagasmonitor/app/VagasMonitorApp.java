package br.com.vagasmonitor.app;

import android.app.Application;

import br.com.vagasmonitor.app.dados.Preferencias;
import br.com.vagasmonitor.app.trabalho.AgendadorMonitoramento;
import br.com.vagasmonitor.app.trabalho.Notificador;

/** Ponto de partida do app: prepara as notificações e agenda a busca automática. */
public class VagasMonitorApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        Notificador.criarCanal(this);
        AgendadorMonitoramento.agendarPeriodico(this, new Preferencias(this).getIntervaloHoras());
    }
}
