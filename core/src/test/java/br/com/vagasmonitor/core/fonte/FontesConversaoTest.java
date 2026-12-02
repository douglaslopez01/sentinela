package br.com.vagasmonitor.core.fonte;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Modalidade;
import br.com.vagasmonitor.core.modelo.Vaga;
import br.com.vagasmonitor.core.util.Json;

/** Testa a leitura dos formatos de cada site com amostras pequenas (sem internet). */
public class FontesConversaoTest {

    private static String nextData(String pageProps) {
        return "<html><script id=\"__NEXT_DATA__\" type=\"application/json\" nonce=\"x\">"
                + "{\"props\":{\"pageProps\":" + pageProps + "}}</script></html>";
    }

    @Test
    public void gupyPortal() throws Exception {
        String html = nextData("{\"initialJobList\":{\"data\":[{\"id\":12844849,"
                + "\"name\":\"Desenvolvedor Full Stack - Junior\",\"careerPageName\":\"BIP Brasil\","
                + "\"publishedDate\":\"2026-11-05T20:57:16.533Z\",\"workplaceType\":\"remote\","
                + "\"city\":\"\",\"state\":\"\",\"jobUrl\":\"https://vemprabip.gupy.io/job/abc\"}]}}");

        List<Vaga> vagas = new GupyPortalFonte(null, "x", true, Categoria.DEV_REMOTO).converter(html);

        assertEquals(1, vagas.size());
        Vaga v = vagas.get(0);
        assertEquals("Gupy:12844849", v.getId());
        assertEquals("BIP Brasil", v.getEmpresa());
        assertEquals(Modalidade.REMOTO, v.getModalidade());
        assertTrue(v.getPublicadaEm() > 0);
    }

    @Test
    public void gupyEmpresa() throws Exception {
        String html = nextData("{\"jobs\":[{\"id\":12736094,\"title\":\"Bombeiro Civil\","
                + "\"workplace\":{\"address\":{\"city\":\"Corumbá\",\"stateShortName\":\"MS\"},"
                + "\"workplaceType\":\"on-site\"}}]}");

        Vaga v = new GupyEmpresaFonte(null, "lhgmining", "LHG Mining", Categoria.CORUMBA).converter(html).get(0);

        assertEquals("Corumbá - MS", v.getLocal());
        assertEquals("LHG Mining", v.getEmpresa());
        assertEquals(Modalidade.PRESENCIAL, v.getModalidade());
        assertEquals("https://lhgmining.gupy.io/jobs/12736094", v.getUrl());
    }

    @Test
    public void solides() throws Exception {
        String json = "{\"totalPages\":1,\"data\":[{\"id\":940018,\"title\":\"Assistente Fiscal I\","
                + "\"city\":{\"name\":\"Ribas do Rio Pardo\"},\"state\":{\"code\":\"MS\"},"
                + "\"homeOffice\":false,\"jobType\":\"presencial\",\"createdAt\":\"2026-10-19\"}]}";

        Vaga v = new SolidesEmpresaFonte(null, "vetorial", "Vetorial", Categoria.CORUMBA)
                .converterPagina(Json.ler(json)).get(0);

        assertEquals("Ribas do Rio Pardo - MS", v.getLocal());
        assertEquals("https://vetorial.vagas.solides.com.br/vaga/940018", v.getUrl());
        assertEquals(Modalidade.PRESENCIAL, v.getModalidade());
    }

    @Test
    public void linkedIn() {
        String html = "<li><div class=\"base-card base-search-card\" data-entity-urn=\"urn:li:jobPosting:4438972097\">"
                + "<a class=\"base-card__full-link\" href=\"https://www.linkedin.com/jobs/view/x-4438972097?pos=1\"></a>"
                + "<h3 class=\"base-search-card__title\"> Desenvolvedor Java Júnior </h3>"
                + "<h4 class=\"base-search-card__subtitle\"><a>Empresa Y</a></h4>"
                + "<span class=\"job-search-card__location\">Brasil</span>"
                + "<time class=\"job-search-card__listdate\" datetime=\"2026-11-10\">1 dia</time></div></li>";

        List<Vaga> vagas = new LinkedInFonte(null, "dev", "Brasil", true, Categoria.DEV_REMOTO, 1).converter(html);

        assertEquals(1, vagas.size());
        assertEquals("LinkedIn:4438972097", vagas.get(0).getId());
        assertEquals("Desenvolvedor Java Júnior", vagas.get(0).getTitulo());
        assertEquals("Empresa Y", vagas.get(0).getEmpresa());
        assertEquals("https://www.linkedin.com/jobs/view/4438972097", vagas.get(0).getUrl());
    }

    /** Sem o filtro "remoto" do LinkedIn, só é home office quando o título/local diz (ex.: "(Remote)"). */
    @Test
    public void linkedInSemFiltroRemotoUsaOTitulo() {
        String html = cartaoLinkedIn("111", "Java Analista de Aplicação/Suporte | Junior (Remote)", "Brasil")
                + cartaoLinkedIn("222", "Desenvolvedor Java Junior", "Blumenau, SC");

        List<Vaga> vagas = new LinkedInFonte(null, "java junior", LinkedInFonte.GEO_ID_BRASIL,
                false, false, 60, Categoria.DEV_REMOTO, 1).converter(html);

        assertEquals(Modalidade.REMOTO, vagas.get(0).getModalidade());
        assertEquals(Modalidade.NAO_INFORMADO, vagas.get(1).getModalidade());
    }

    private static String cartaoLinkedIn(String id, String titulo, String local) {
        return "<li><div class=\"base-card base-search-card\" data-entity-urn=\"urn:li:jobPosting:" + id + "\">"
                + "<a class=\"base-card__full-link\" href=\"https://www.linkedin.com/jobs/view/x-" + id + "\"></a>"
                + "<h3 class=\"base-search-card__title\">" + titulo + "</h3>"
                + "<h4 class=\"base-search-card__subtitle\"><a>Empresa</a></h4>"
                + "<span class=\"job-search-card__location\">" + local + "</span></div></li>";
    }

    @Test
    public void gitHubAcrescentaNivelDaEtiqueta() throws Exception {
        String json = "[{\"number\":12493,\"title\":\"[Remoto] Desenvolvedor Python @ Acme\","
                + "\"html_url\":\"https://github.com/backend-br/vagas/issues/12493\","
                + "\"created_at\":\"2026-11-10T12:00:00Z\","
                + "\"labels\":[{\"name\":\"Remoto\"},{\"name\":\"Júnior\"}]},"
                + "{\"number\":1,\"title\":\"PR\",\"pull_request\":{}}]";

        List<Vaga> vagas = new GitHubVagasFonte(null, "backend-br/vagas", Categoria.DEV_REMOTO)
                .converter(Json.ler(json));

        assertEquals(1, vagas.size());
        assertEquals("[Remoto] Desenvolvedor Python @ Acme · Júnior", vagas.get(0).getTitulo());
        assertEquals("Acme", vagas.get(0).getEmpresa());
        assertEquals(Modalidade.REMOTO, vagas.get(0).getModalidade());
    }
}
