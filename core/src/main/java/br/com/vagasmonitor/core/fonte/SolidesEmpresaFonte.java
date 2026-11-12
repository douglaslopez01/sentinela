package br.com.vagasmonitor.core.fonte;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonElement;

import br.com.vagasmonitor.core.http.ClienteHttp;
import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Modalidade;
import br.com.vagasmonitor.core.modelo.Vaga;
import br.com.vagasmonitor.core.util.Json;
import br.com.vagasmonitor.core.util.Textos;

/**
 * Lê as vagas de UMA empresa na plataforma Sólides, ex.: https://vetorial.vagas.solides.com.br
 * (a Vetorial divulga suas vagas por lá).
 */
public class SolidesEmpresaFonte implements FonteDeVagas {

    private static final String API = "https://apigw.solides.com.br/jobs/v3/companies/";
    /** A API recusa (HTTP 400) páginas grandes demais. */
    private static final int POR_PAGINA = 20;
    private static final int MAX_PAGINAS = 10;

    private final ClienteHttp http;
    private final String slug;
    private final String nomeEmpresa;
    private final Categoria categoria;

    /**
     * @param slug        parte antes de ".vagas.solides.com.br" (ex.: "vetorial")
     * @param nomeEmpresa nome exibido no aplicativo (ex.: "Vetorial")
     */
    public SolidesEmpresaFonte(ClienteHttp http, String slug, String nomeEmpresa, Categoria categoria) {
        this.http = http;
        this.slug = slug;
        this.nomeEmpresa = nomeEmpresa;
        this.categoria = categoria;
    }

    @Override
    public String nome() {
        return "Sólides · " + nomeEmpresa;
    }

    @Override
    public List<Vaga> buscar() throws IOException {
        List<Vaga> vagas = new ArrayList<>();
        int totalPaginas = 1;
        for (int pagina = 1; pagina <= totalPaginas && pagina <= MAX_PAGINAS; pagina++) {
            String url = API + slug + "/vacancies?take=" + POR_PAGINA + "&page=" + pagina;
            JsonElement resposta = Json.ler(http.get(url));
            totalPaginas = Json.inteiro(resposta, 1, "totalPages");
            vagas.addAll(converterPagina(resposta));
        }
        return vagas;
    }

    List<Vaga> converterPagina(JsonElement resposta) {
        List<Vaga> vagas = new ArrayList<>();
        for (JsonElement item : Json.lista(resposta, "data")) {
            String id = Json.texto(item, "id");
            if (id.isEmpty()) {
                continue;
            }
            Modalidade modalidade = Json.booleano(item, "homeOffice")
                    ? Modalidade.REMOTO
                    : Modalidade.deTexto(Json.texto(item, "jobType"));
            vagas.add(Vaga.builder()
                    .fonte(nome())
                    .idExterno(id)
                    .titulo(Json.texto(item, "title"))
                    .empresa(nomeEmpresa)
                    .local(Textos.juntarLocal(Json.texto(item, "city", "name"), Json.texto(item, "state", "code")))
                    .modalidade(modalidade)
                    .categoria(categoria)
                    .url("https://" + slug + ".vagas.solides.com.br/vaga/" + id)
                    .publicadaEm(Textos.dataIsoParaMillis(Json.texto(item, "createdAt")))
                    .build());
        }
        return vagas;
    }
}
