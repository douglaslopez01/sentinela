package br.com.vagasmonitor.core.fonte;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import br.com.vagasmonitor.core.http.ClienteHttp;
import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Modalidade;
import br.com.vagasmonitor.core.modelo.Vaga;
import br.com.vagasmonitor.core.util.Textos;

/**
 * Busca vagas na listagem pública do LinkedIn (a mesma exibida para quem
 * não está logado em linkedin.com/jobs). Não usa login nem dados pessoais.
 */
public class LinkedInFonte implements FonteDeVagas {

    private static final String URL_BUSCA =
            "https://www.linkedin.com/jobs-guest/jobs/api/seeMoreJobPostings/search";
    /** Código do LinkedIn para "Remoto" no filtro de tipo de trabalho. */
    private static final String TRABALHO_REMOTO = "2";
    /** Códigos do LinkedIn para nível "Estágio" (1) e "Assistente/Júnior" (2). */
    private static final String NIVEIS_INICIAIS = "1%2C2";
    /** Padrão: vagas publicadas nos últimos 7 dias. */
    private static final int DIAS_PADRAO = 7;

    private final ClienteHttp http;
    private final String palavrasChave;
    private final String localizacao;
    private final boolean filtroRemoto;
    private final boolean filtroNivelInicial;
    private final int dias;
    private final Categoria categoria;
    private final int maxPaginas;

    /** Código de região do LinkedIn para o Brasil inteiro. */
    public static final String GEO_ID_BRASIL = "106057199";

    /**
     * @param localizacao               texto ("Corumbá, Mato Grosso do Sul, Brasil") ou geoId ({@link #GEO_ID_BRASIL})
     * @param somenteRemotoNivelInicial true = filtra no próprio LinkedIn por remoto + estágio/júnior
     */
    public LinkedInFonte(ClienteHttp http, String palavrasChave, String localizacao,
                         boolean somenteRemotoNivelInicial, Categoria categoria, int maxPaginas) {
        this(http, palavrasChave, localizacao, somenteRemotoNivelInicial, somenteRemotoNivelInicial,
                DIAS_PADRAO, categoria, maxPaginas);
    }

    /**
     * @param filtroRemoto       true = pede ao LinkedIn só vagas marcadas como remotas. Atenção: muitas
     *                           vagas remotas dizem "Remote" só no título e ficam de fora desse filtro.
     * @param filtroNivelInicial true = pede ao LinkedIn só nível estágio/júnior
     * @param dias               até quantos dias depois de publicada (vagas abertas há semanas ainda contam)
     */
    public LinkedInFonte(ClienteHttp http, String palavrasChave, String localizacao, boolean filtroRemoto,
                         boolean filtroNivelInicial, int dias, Categoria categoria, int maxPaginas) {
        this.http = http;
        this.palavrasChave = palavrasChave;
        this.localizacao = localizacao;
        this.filtroRemoto = filtroRemoto;
        this.filtroNivelInicial = filtroNivelInicial;
        this.dias = dias;
        this.categoria = categoria;
        this.maxPaginas = maxPaginas;
    }

    @Override
    public String nome() {
        return "LinkedIn";
    }

    @Override
    public List<Vaga> buscar() throws IOException {
        List<Vaga> vagas = new ArrayList<>();
        int inicio = 0;
        for (int pagina = 0; pagina < maxPaginas; pagina++) {
            String html;
            try {
                html = http.get(montarUrl(inicio));
            } catch (IOException e) {
                if (pagina == 0) {
                    throw e;
                }
                break; // a 1ª página veio: fica com o que já encontrou em vez de perder tudo
            }
            List<Vaga> daPagina = converter(html);
            if (daPagina.isEmpty()) {
                break;
            }
            vagas.addAll(daPagina);
            inicio += daPagina.size();
        }
        return vagas;
    }

    private String montarUrl(int inicio) {
        // Localização pode ser um código de região do LinkedIn (geoId) ou um texto.
        String parametroLocal = localizacao.matches("\\d+")
                ? "&geoId=" + localizacao
                : "&location=" + Textos.codificarUrl(localizacao);
        StringBuilder url = new StringBuilder(URL_BUSCA)
                .append("?keywords=").append(Textos.codificarUrl(palavrasChave))
                .append(parametroLocal)
                .append("&f_TPR=r").append(dias * 24L * 60 * 60)   // "r604800" = 7 dias, em segundos
                .append("&start=").append(inicio);
        if (filtroRemoto) {
            url.append("&f_WT=").append(TRABALHO_REMOTO);
        }
        if (filtroNivelInicial) {
            url.append("&f_E=").append(NIVEIS_INICIAIS);
        }
        return url.toString();
    }

    List<Vaga> converter(String html) {
        Document doc = Jsoup.parse(html);
        List<Vaga> vagas = new ArrayList<>();
        for (Element card : doc.select("div.base-search-card")) {
            String urn = card.attr("data-entity-urn");          // "urn:li:jobPosting:4438972097"
            String id = urn.substring(urn.lastIndexOf(':') + 1);
            Element link = card.selectFirst("a.base-card__full-link");
            String titulo = texto(card, "h3.base-search-card__title");
            if (id.isEmpty() || link == null || titulo.isEmpty()) {
                continue;
            }
            String local = texto(card, "span.job-search-card__location");
            Element data = card.selectFirst("time[datetime]");
            vagas.add(Vaga.builder()
                    .fonte(nome())
                    .idExterno(id)
                    .titulo(titulo)
                    .empresa(texto(card, "h4.base-search-card__subtitle"))
                    .local(local)
                    .modalidade(modalidade(titulo, local))
                    .categoria(categoria)
                    .url("https://www.linkedin.com/jobs/view/" + id)
                    .publicadaEm(data == null ? 0 : Textos.dataIsoParaMillis(data.attr("datetime")))
                    .build());
        }
        return vagas;
    }

    /**
     * Com o filtro "remoto" ligado a vaga é remota, a não ser que o próprio
     * título diga "presencial" ou "híbrido" (acontece no LinkedIn).
     */
    private Modalidade modalidade(String titulo, String local) {
        Modalidade peloTexto = Modalidade.deTexto(titulo + " " + local);
        if (!filtroRemoto) {
            return peloTexto; // sem o filtro do LinkedIn: só é remota se o título/local disser ("Remote", "Home office")
        }
        return peloTexto == Modalidade.PRESENCIAL || peloTexto == Modalidade.HIBRIDO ? peloTexto : Modalidade.REMOTO;
    }

    private static String texto(Element pai, String seletor) {
        Element e = pai.selectFirst(seletor);
        return e == null ? "" : e.text().trim();
    }
}
