package br.com.vagasmonitor.core.fonte;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;

import br.com.vagasmonitor.core.http.ClienteHttp;
import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Modalidade;
import br.com.vagasmonitor.core.modelo.Vaga;
import br.com.vagasmonitor.core.util.Json;
import br.com.vagasmonitor.core.util.Textos;

/**
 * Repositórios da comunidade brasileira onde empresas publicam vagas de TI
 * como "issues" no GitHub (ex.: github.com/backend-br/vagas). Usa a API
 * pública e gratuita do GitHub.
 */
public class GitHubVagasFonte implements FonteDeVagas {

    /** "Desenvolvedor Júnior @ Empresa X" → "Empresa X" */
    private static final Pattern EMPRESA_APOS_ARROBA = Pattern.compile("@\\s*([^\\[\\]|()–-]+)");

    private final ClienteHttp http;
    private final String repositorio;
    private final Categoria categoria;

    /** @param repositorio no formato "dono/nome", ex.: "backend-br/vagas" */
    public GitHubVagasFonte(ClienteHttp http, String repositorio, Categoria categoria) {
        this.http = http;
        this.repositorio = repositorio;
        this.categoria = categoria;
    }

    @Override
    public String nome() {
        return "GitHub · " + repositorio;
    }

    @Override
    public List<Vaga> buscar() throws IOException {
        String url = "https://api.github.com/repos/" + repositorio
                + "/issues?state=open&per_page=60&sort=created&direction=desc";
        String json = http.get(url, Collections.singletonMap("Accept", "application/vnd.github+json"));
        return converter(Json.ler(json));
    }

    List<Vaga> converter(JsonElement issues) {
        List<Vaga> vagas = new ArrayList<>();
        if (!issues.isJsonArray()) {
            return vagas;
        }
        for (JsonElement issue : issues.getAsJsonArray()) {
            if (Json.objeto(issue, "pull_request") != null) {
                continue; // a API de issues também devolve pull requests
            }
            String titulo = Json.texto(issue, "title");
            String etiquetas = etiquetas(issue);
            String id = Json.texto(issue, "number");
            if (titulo.isEmpty() || id.isEmpty()) {
                continue;
            }
            // Atualizações automáticas de bibliotecas e vagas abandonadas ("Stale") não são vagas abertas.
            if (etiquetas.contains("dependencies") || etiquetas.contains("stale")) {
                continue;
            }
            vagas.add(Vaga.builder()
                    .fonte(nome())
                    .idExterno(id)
                    .titulo(tituloComNivel(titulo, etiquetas))
                    .empresa(empresa(titulo))
                    .local(etiquetas.contains("remot") ? "Remoto" : "")
                    .modalidade(Modalidade.deTexto(etiquetas + " " + titulo))
                    .categoria(categoria)
                    .url(Json.texto(issue, "html_url"))
                    .publicadaEm(Textos.dataIsoParaMillis(Json.texto(issue, "created_at")))
                    .build());
        }
        return vagas;
    }

    /** Todas as etiquetas da issue, normalizadas e separadas por espaço. */
    private static String etiquetas(JsonElement issue) {
        StringBuilder sb = new StringBuilder();
        for (JsonElement label : Json.lista(issue, "labels")) {
            sb.append(Textos.normalizar(Json.texto(label, "name"))).append(' ');
        }
        return sb.toString();
    }

    /**
     * Muitas vagas indicam o nível só na etiqueta (ex.: "Júnior"), não no título.
     * Nesse caso o nível é acrescentado ao título para o filtro funcionar.
     */
    private static String tituloComNivel(String titulo, String etiquetas) {
        String t = Textos.normalizar(titulo);
        if (etiquetas.contains("junior") && !t.contains("junior") && !t.contains("jr")) {
            return titulo + " · Júnior";
        }
        if (etiquetas.contains("estagi") && !t.contains("estagi")) {
            return titulo + " · Estágio";
        }
        if (etiquetas.contains("trainee") && !t.contains("trainee")) {
            return titulo + " · Trainee";
        }
        return titulo;
    }

    /**
     * Tenta descobrir a empresa pelo padrão dos títulos:
     * "Dev Júnior @ Empresa" ou "Dev Júnior - Empresa" (último trecho após " - ").
     */
    static String empresa(String titulo) {
        Matcher m = EMPRESA_APOS_ARROBA.matcher(titulo);
        if (m.find()) {
            return m.group(1).trim();
        }
        int ultimoTraco = titulo.lastIndexOf(" - ");
        if (ultimoTraco > 0) {
            String trecho = titulo.substring(ultimoTraco + 3).trim();
            if (!trecho.isEmpty() && trecho.length() <= 40) {
                return trecho;
            }
        }
        return "";
    }
}
