package br.com.vagasmonitor.core.filtro;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import br.com.vagasmonitor.core.config.ConfiguracaoPadrao;
import br.com.vagasmonitor.core.http.ClienteHttp;
import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Vaga;
import br.com.vagasmonitor.core.monitor.FonteMonitorada;
import br.com.vagasmonitor.core.util.Textos;

/**
 * Ferramenta de diagnóstico (não é teste automático): roda as buscas do painel Dev de verdade
 * e lista as vagas que parecem júnior/estágio mas foram RECUSADAS pelo filtro, com o motivo
 * (dev? nível? remoto? recente?). Use quando suspeitar que o Sentinela está deixando vagas de fora.
 * Rodar (na pasta core, depois de "mvnw package" e "mvnw -pl core dependency:build-classpath
 * -Dmdep.outputFile=target/cp.txt"):
 *   java -cp "target/classes;target/test-classes;<conteúdo de target/cp.txt>" \
 *        br.com.vagasmonitor.core.filtro.DiagnosticoJunior
 */
public final class DiagnosticoJunior {

    private static final Pattern PARECE_INICIAL = Pattern.compile(
            "\\b(jr|junior|estagi\\w*|trainee|intern\\w*|entry|early|aprendiz|bolsista|i|1|nivel i|nivel 1)\\b");

    public static void main(String[] args) {
        ClienteHttp http = new ClienteHttp();
        Map<String, int[]> totais = new LinkedHashMap<>();
        long agora = System.currentTimeMillis();
        for (FonteMonitorada fm : ConfiguracaoPadrao.fontes(http)) {
            String nome = fm.getFonte().nome();
            try {
                for (Vaga v : fm.getFonte().buscar()) {
                    if (v.getCategoria() != Categoria.DEV_REMOTO) {
                        break; // fonte de Corumbá
                    }
                    int[] t = totais.computeIfAbsent(nome, k -> new int[2]);
                    t[0]++;
                    if (fm.getFiltro().aceita(v)) {
                        t[1]++;
                        continue;
                    }
                    String titulo = Textos.normalizar(v.getTitulo());
                    boolean pareceInicial = PARECE_INICIAL.matcher(titulo).find();
                    boolean dev = Filtros.tituloDeDev(v.getTitulo());
                    if (pareceInicial || (dev && nome.startsWith("LinkedIn"))) {
                        System.out.printf("RECUSADA | %-22s | dev=%-5s nivel=%-5s remoto=%-5s recente=%-5s | %s | %s | %s | %s%n",
                                nome, dev, Filtros.tituloNivelInicial(v.getTitulo()),
                                Filtros.homeOffice().aceita(v),
                                Filtros.publicacaoRecente(v.getPublicadaEm(), agora),
                                v.getModalidade(), v.getTitulo(), v.getEmpresa(), v.getLocal());
                    }
                }
            } catch (Exception e) {
                System.out.println("ERRO     | " + nome + " | " + e.getMessage());
            }
        }
        System.out.println();
        totais.forEach((k, t) -> System.out.printf("TOTAL    | %-22s | recebidas=%3d aceitas=%3d%n", k, t[0], t[1]));
    }
}
