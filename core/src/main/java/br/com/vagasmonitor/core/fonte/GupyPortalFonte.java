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
 * Busca no portal da Gupy (portal.gupy.io), onde centenas de empresas
 * brasileiras publicam vagas. Lê a primeira página de resultados de um termo.
 */
public class GupyPortalFonte implements FonteDeVagas {

    static final String PLATAFORMA = "Gupy";
    private static final String URL_BUSCA = "https://portal.gupy.io/job-search/term=";

    /** Vagas por página no portal da Gupy. */
    private static final int POR_PAGINA = 12;

    private final ClienteHttp http;
    private final String termo;
    private final boolean somenteRemoto;
    private final Categoria categoria;
    private final int maxPaginas;

    public GupyPortalFonte(ClienteHttp http, String termo, boolean somenteRemoto, Categoria categoria) {
        this(http, termo, somenteRemoto, categoria, 1);
    }

    /** @param maxPaginas quantas páginas de resultado ler (12 vagas cada) */
    public GupyPortalFonte(ClienteHttp http, String termo, boolean somenteRemoto, Categoria categoria,
                           int maxPaginas) {
        this.http = http;
        this.termo = termo;
        this.somenteRemoto = somenteRemoto;
        this.categoria = categoria;
        this.maxPaginas = Math.max(1, maxPaginas);
    }

    @Override
    public String nome() {
        return PLATAFORMA;
    }

    @Override
    public List<Vaga> buscar() throws IOException {
        String base = URL_BUSCA + Textos.codificarUrl(termo)
                + (somenteRemoto ? "&workplaceTypes%5B%5D=remote" : "");
        List<Vaga> vagas = new ArrayList<>();
        for (int pagina = 1; pagina <= maxPaginas; pagina++) {
            List<Vaga> daPagina = converter(http.get(pagina == 1 ? base : base + "&page=" + pagina));
            vagas.addAll(daPagina);
            if (daPagina.size() < POR_PAGINA) {
                break; // última página
            }
        }
        return vagas;
    }

    /** Separado de {@link #buscar()} para poder ser testado com HTML salvo. */
    List<Vaga> converter(String html) throws IOException {
        JsonObject pageProps = Json.pagePropsNextJs(html);
        List<Vaga> vagas = new ArrayList<>();
        for (JsonElement item : Json.lista(pageProps, "initialJobList", "data")) {
            String url = Json.texto(item, "jobUrl");
            String id = Json.texto(item, "id");
            if (url.isEmpty() || id.isEmpty()) {
                continue;
            }
            vagas.add(Vaga.builder()
                    .fonte(nome())
                    .idExterno(id)
                    .titulo(Json.texto(item, "name"))
                    .empresa(Json.texto(item, "careerPageName"))
                    .local(Textos.juntarLocal(Json.texto(item, "city"), Json.texto(item, "state")))
                    .modalidade(Modalidade.deTexto(Json.texto(item, "workplaceType")))
                    .categoria(categoria)
                    .url(url)
                    .publicadaEm(Textos.dataIsoParaMillis(Json.texto(item, "publishedDate")))
                    .build());
        }
        return vagas;
    }
}
