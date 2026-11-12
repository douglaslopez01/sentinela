package br.com.vagasmonitor.core.cli;

import java.util.Map;

import br.com.vagasmonitor.core.config.ConfiguracaoPadrao;
import br.com.vagasmonitor.core.http.ClienteHttp;
import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Vaga;
import br.com.vagasmonitor.core.monitor.MonitorDeVagas;
import br.com.vagasmonitor.core.monitor.ResultadoMonitoramento;

/**
 * Versão de terminal do monitor, para testar as buscas no PC sem celular.
 * Execute com: {@code gradlew :core:monitorar}
 */
public final class MonitorCli {

    private MonitorCli() { }

    public static void main(String[] args) {
        System.out.println("Buscando vagas... (pode levar até 1 minuto)\n");
        long inicio = System.currentTimeMillis();

        ResultadoMonitoramento resultado =
                new MonitorDeVagas(ConfiguracaoPadrao.fontes(new ClienteHttp())).executar();

        for (Categoria categoria : Categoria.values()) {
            if (categoria == Categoria.WHATSAPP) {
                continue; // WhatsApp só existe no celular
            }
            System.out.println("=== " + categoria.getDescricao() + " ===");
            int total = 0;
            for (Vaga v : resultado.getVagas()) {
                if (v.getCategoria() == categoria) {
                    System.out.println(" • " + v);
                    System.out.println("   " + v.getUrl());
                    total++;
                }
            }
            System.out.println("Total: " + total + "\n");
        }

        if (!resultado.getErros().isEmpty()) {
            System.out.println("Fontes com problema:");
            for (Map.Entry<String, String> e : resultado.getErros().entrySet()) {
                System.out.println(" ! " + e.getKey() + ": " + e.getValue());
            }
        }
        System.out.printf("%nConcluído em %.1f s%n", (System.currentTimeMillis() - inicio) / 1000.0);
    }
}
