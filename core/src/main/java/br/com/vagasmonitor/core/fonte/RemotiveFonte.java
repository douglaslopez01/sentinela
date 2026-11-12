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
 * Remotive (remotive.com): site internacional só de vagas remotas, com API
 * pública. Vagas costumam ser em inglês.
 */
public class RemotiveFonte implements FonteDeVagas {

    private static final String API = "https://remotive.com/api/remote-jobs?category=software-dev&limit=150";

    private final ClienteHttp http;
    private final Categoria categoria;

    public RemotiveFonte(ClienteHttp http, Categoria categoria) {
        this.http = http;
        this.categoria = categoria;
    }

    @Override
    public String nome() {
        return "Remotive";
    }

    @Override
    public List<Vaga> buscar() throws IOException {
        return converter(Json.ler(http.get(API)));
    }

    List<Vaga> converter(JsonElement resposta) {
        List<Vaga> vagas = new ArrayList<>();
        for (JsonElement item : Json.lista(resposta, "jobs")) {
            String id = Json.texto(item, "id");
            String url = Json.texto(item, "url");
            if (id.isEmpty() || url.isEmpty()) {
                continue;
            }
            vagas.add(Vaga.builder()
                    .fonte(nome())
                    .idExterno(id)
                    .titulo(Json.texto(item, "title"))
                    .empresa(Json.texto(item, "company_name"))
                    .local(Json.texto(item, "candidate_required_location"))
                    .modalidade(Modalidade.REMOTO)
                    .categoria(categoria)
                    .url(url)
                    .publicadaEm(Textos.dataIsoParaMillis(Json.texto(item, "publication_date")))
                    .build());
        }
        return vagas;
    }
}
