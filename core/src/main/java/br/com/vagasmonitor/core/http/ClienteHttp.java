package br.com.vagasmonitor.core.http;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Cliente HTTP compartilhado por todas as fontes.
 * <p>
 * Faz requisições "educadas": identifica o aplicativo no User-Agent e espera
 * um intervalo mínimo entre duas requisições ao mesmo site, para não
 * sobrecarregar ninguém.
 */
public class ClienteHttp {

    public static final String USER_AGENT = "VagasMonitor/1.0 (aplicativo pessoal de busca de vagas)";

    private static final int TENTATIVAS = 2;
    private static final long INTERVALO_MINIMO_POR_SITE_MS = 1500;
    /** O LinkedIn bloqueia (HTTP 429) quem busca rápido demais, então esperamos mais. */
    private static final long INTERVALO_MINIMO_LINKEDIN_MS = 7000;
    /** Depois de um "HTTP 429 - muitas requisições", o site fica em pausa por este tempo. */
    private static final long PAUSA_APOS_429_MS = 45_000;

    private final OkHttpClient http;
    private final Map<String, Long> ultimaRequisicaoPorSite = new HashMap<>();

    public ClienteHttp() {
        this(new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .followRedirects(true)
                .build());
    }

    public ClienteHttp(OkHttpClient http) {
        this.http = http;
    }

    /** Baixa o conteúdo da URL como texto. Lança {@link IOException} se a resposta não for 2xx. */
    public String get(String url) throws IOException {
        return get(url, Collections.emptyMap());
    }

    /**
     * Faz a requisição. Se a conexão falhar (internet instável) ou o site der
     * erro 5xx, tenta mais uma vez antes de desistir. Se o site pedir para ir
     * mais devagar (429), pausa todas as requisições a ele e tenta de novo depois.
     */
    public String get(String url, Map<String, String> cabecalhos) throws IOException {
        IOException ultimoErro = null;
        for (int tentativa = 1; tentativa <= TENTATIVAS; tentativa++) {
            aguardarVez(url);
            try {
                return executar(url, cabecalhos);
            } catch (RespostaHttpException e) {
                if (e.getCodigo() == 429) {
                    pausarSite(url, PAUSA_APOS_429_MS);
                } else if (!e.valeTentarDeNovo()) {
                    throw e;
                }
                ultimoErro = e;
            } catch (IOException falhaDeConexao) {
                ultimoErro = falhaDeConexao;
            }
        }
        throw ultimoErro;
    }

    private String executar(String url, Map<String, String> cabecalhos) throws IOException {
        Request.Builder requisicao = new Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "pt-BR,pt;q=0.9");
        cabecalhos.forEach(requisicao::header);

        try (Response resposta = http.newCall(requisicao.build()).execute()) {
            if (!resposta.isSuccessful()) {
                throw new RespostaHttpException(resposta.code(), host(url));
            }
            ResponseBody corpo = resposta.body();
            return corpo == null ? "" : corpo.string();
        }
    }

    /** Garante o intervalo mínimo entre requisições ao mesmo site. */
    private void aguardarVez(String url) throws IOException {
        String site = host(url);
        long espera;
        synchronized (ultimaRequisicaoPorSite) {
            long agora = System.currentTimeMillis();
            long intervalo = site.endsWith("linkedin.com") ? INTERVALO_MINIMO_LINKEDIN_MS : INTERVALO_MINIMO_POR_SITE_MS;
            long proximaLiberada = ultimaRequisicaoPorSite.getOrDefault(site, 0L) + intervalo;
            long horario = Math.max(agora, proximaLiberada);
            ultimaRequisicaoPorSite.put(site, horario);
            espera = horario - agora;
        }
        if (espera > 0) {
            try {
                Thread.sleep(espera);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Busca interrompida", e);
            }
        }
    }

    /** Nenhuma requisição a este site sai antes de passar a pausa. */
    private void pausarSite(String url, long pausaMs) {
        String site = host(url);
        synchronized (ultimaRequisicaoPorSite) {
            long liberadoEm = System.currentTimeMillis() + pausaMs;
            ultimaRequisicaoPorSite.merge(site, liberadoEm, Math::max);
        }
    }

    private static String host(String url) {
        HttpUrl u = HttpUrl.parse(url);
        return u == null ? url : u.host();
    }
}
