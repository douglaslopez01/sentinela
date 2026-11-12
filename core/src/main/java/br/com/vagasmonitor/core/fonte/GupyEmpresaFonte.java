package br.com.vagasmonitor.core.fonte;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import br.com.vagasmonitor.core.http.ClienteHttp;
import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Modalidade;
import br.com.vagasmonitor.core.modelo.Vaga;
import br.com.vagasmonitor.core.util.Json;
import br.com.vagasmonitor.core.util.Textos;

/**
 * Lê a página de carreiras de UMA empresa na Gupy, ex.: https://lhgmining.gupy.io
 * Traz todas as vagas abertas dessa empresa.
 */
public class GupyEmpresaFonte implements FonteDeVagas {

    private final ClienteHttp http;
    private final String subdominio;
    private final String nomeEmpresa;
    private final Categoria categoria;

    /**
     * @param subdominio  parte antes de ".gupy.io" (ex.: "lhgmining")
     * @param nomeEmpresa nome exibido no aplicativo (ex.: "LHG Mining")
     */
    public GupyEmpresaFonte(ClienteHttp http, String subdominio, String nomeEmpresa, Categoria categoria) {
        this.http = http;
        this.subdominio = subdominio;
        this.nomeEmpresa = nomeEmpresa;
        this.categoria = categoria;
    }

    @Override
    public String nome() {
        return "Gupy · " + nomeEmpresa;
    }

    @Override
    public List<Vaga> buscar() throws IOException {
        return converter(http.get(urlBase() + "/"));
    }

    private String urlBase() {
        return "https://" + subdominio + ".gupy.io";
    }

    List<Vaga> converter(String html) throws IOException {
        JsonObject pageProps = Json.pagePropsNextJs(html);
        List<Vaga> vagas = new ArrayList<>();
        for (JsonElement item : Json.lista(pageProps, "jobs")) {
            String id = Json.texto(item, "id");
            if (id.isEmpty()) {
                continue;
            }
            JsonObject endereco = Json.objeto(item, "workplace", "address");
            vagas.add(Vaga.builder()
                    // Mesmo id do portal da Gupy: assim a vaga não aparece duplicada.
                    .fonte(GupyPortalFonte.PLATAFORMA)
                    .idExterno(id)
                    .titulo(Json.texto(item, "title"))
                    .empresa(nomeEmpresa)
                    .local(Textos.juntarLocal(Json.texto(endereco, "city"), Json.texto(endereco, "stateShortName")))
                    .modalidade(Modalidade.deTexto(Json.texto(item, "workplace", "workplaceType")))
                    .categoria(categoria)
                    .url(urlBase() + "/jobs/" + id)
                    .publicadaEm(Textos.dataIsoParaMillis(Json.texto(item, "publishedDate")))
                    .build());
        }
        return vagas;
    }
}
