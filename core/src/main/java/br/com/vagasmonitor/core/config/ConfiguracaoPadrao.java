package br.com.vagasmonitor.core.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import br.com.vagasmonitor.core.filtro.FiltroVaga;
import br.com.vagasmonitor.core.filtro.Filtros;
import br.com.vagasmonitor.core.fonte.GitHubVagasFonte;
import br.com.vagasmonitor.core.fonte.GupyEmpresaFonte;
import br.com.vagasmonitor.core.fonte.GupyPortalFonte;
import br.com.vagasmonitor.core.fonte.LinkedInFonte;
import br.com.vagasmonitor.core.fonte.RemotiveFonte;
import br.com.vagasmonitor.core.fonte.SolidesEmpresaFonte;
import br.com.vagasmonitor.core.http.ClienteHttp;
import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.monitor.FonteMonitorada;

/**
 * TUDO o que o sistema monitora está definido aqui.
 * <p>
 * Quer acompanhar mais uma empresa ou um termo de busca? Edite as listas abaixo.
 */
public final class ConfiguracaoPadrao {

    private ConfiguracaoPadrao() { }

    // ---------------------------------------------------------------------
    // Painel "Corumbá-MS"
    // ---------------------------------------------------------------------

    /** Empresas com página de carreiras na Gupy (endereço: https://{codigo}.gupy.io). */
    static final List<Empresa> EMPRESAS_GUPY = Arrays.asList(
            new Empresa("lhgmining", "LHG Mining"));

    /** Empresas com página de carreiras na Sólides (endereço: https://{codigo}.vagas.solides.com.br). */
    static final List<Empresa> EMPRESAS_SOLIDES = Arrays.asList(
            new Empresa("vetorial", "Vetorial"));

    /** Termos buscados no portal da Gupy para achar vagas na cidade. */
    static final List<String> TERMOS_GUPY_CORUMBA = Arrays.asList("Corumbá", "Ladário");

    static final String LOCAL_LINKEDIN_CORUMBA = "Corumbá, Mato Grosso do Sul, Brasil";

    // ---------------------------------------------------------------------
    // Painel "Dev Júnior / Estágio (home office)"
    // ---------------------------------------------------------------------

    /**
     * Buscas no portal da Gupy (só vagas remotas). Cada página tem 12 vagas.
     * Termos amplos ("java", "junior") leem várias páginas e o filtro separa
     * o que é estágio/júnior de dev; termos exatos pegam o que os amplos deixam passar.
     */
    static final List<Busca> BUSCAS_GUPY_DEV = Arrays.asList(
            // Java em primeiro lugar: a tecnologia principal
            new Busca("java", 6),
            new Busca("spring", 2),
            new Busca("desenvolvedor java", 2),
            // Nível de entrada em qualquer tecnologia
            new Busca("junior", 4),
            new Busca("estágio", 4),
            new Busca("estagiário", 2),
            new Busca("trainee", 1),
            // Área de desenvolvimento
            new Busca("desenvolvedor", 4),
            new Busca("programador", 2),
            new Busca("back-end", 2),
            new Busca("full stack", 2),
            new Busca("analista de sistemas", 2),
            new Busca("estágio desenvolvimento", 1),
            new Busca("estágio ti", 1));

    /**
     * Buscas no LinkedIn (remoto + nível estágio/júnior, últimos 30 dias). O LinkedIn bloqueia
     * quem faz muitas buscas seguidas, então há pausa de 7 s entre elas.
     * Antes eram só 7 dias: vagas júnior que continuam abertas há 2 ou 3 semanas ficavam de fora.
     */
    static final int DIAS_LINKEDIN_DEV = 30;
    static final List<Busca> BUSCAS_LINKEDIN_DEV = Arrays.asList(
            // O LinkedIn devolve só 10 vagas por página: os termos principais leem mais páginas.
            new Busca("java", 5),
            new Busca("desenvolvedor java", 3),
            new Busca("spring boot", 2),
            new Busca("desenvolvedor junior", 4),
            new Busca("desenvolvedor", 3),
            new Busca("estágio desenvolvimento", 3),
            new Busca("estágio ti", 2),
            new Busca("programador", 3));

    /**
     * A busca exata "java junior" (a mesma que a pessoa faz no site do LinkedIn), com janela de 90 dias.
     * Vai duas vezes: com o filtro "remoto" do LinkedIn e SEM ele, porque muitas vagas dizem
     * "(Remote)" só no título e o LinkedIn não as marca como remotas. Na busca sem filtro,
     * o Sentinela só aceita a vaga se o título ou o local disser remoto/home office.
     */
    static final int DIAS_LINKEDIN_JAVA_JUNIOR = 90;
    static final List<Busca> BUSCAS_LINKEDIN_JAVA_JUNIOR = Arrays.asList(
            new Busca("java junior", 4),
            new Busca("java estagio", 2));

    /**
     * Empresas vigiadas de perto no LinkedIn: todas as vagas de dev de estágio/júnior delas,
     * em qualquer modalidade (não só home office). Para incluir outra empresa, acrescente aqui.
     * Nessas buscas o LinkedIn ignora os filtros de "remoto" e "nível", então o Sentinela filtra sozinho.
     */
    static final List<EmpresaVigiada> EMPRESAS_VIGIADAS = Arrays.asList(
            new EmpresaVigiada("luizalabs", "Luizalabs", "Magalu"),
            new EmpresaVigiada("magalu", "Magalu", "Luizalabs", "Magazine Luiza"),
            new EmpresaVigiada("gazin", "Gazin"));

    /**
     * Repositórios do GitHub onde a comunidade brasileira publica vagas de TI.
     * O da SouJava (grupo de usuários Java do Brasil) só tem vagas de Java.
     */
    static final List<String> REPOSITORIOS_GITHUB = Arrays.asList(
            "soujava/vagas-java", "backend-br/vagas", "frontendbr/vagas");

    /** Monta a lista de todas as fontes com seus filtros. */
    public static List<FonteMonitorada> fontes(ClienteHttp http) {
        List<FonteMonitorada> fontes = new ArrayList<>();
        adicionarFontesCorumba(fontes, http);
        adicionarFontesDevRemoto(fontes, http);
        return fontes;
    }

    private static void adicionarFontesCorumba(List<FonteMonitorada> fontes, ClienteHttp http) {
        Categoria c = Categoria.CORUMBA;

        // Empresas acompanhadas: todas as vagas abertas delas.
        for (Empresa e : EMPRESAS_GUPY) {
            fontes.add(new FonteMonitorada(new GupyEmpresaFonte(http, e.codigo, e.nome, c), FiltroVaga.todas()));
        }
        for (Empresa e : EMPRESAS_SOLIDES) {
            fontes.add(new FonteMonitorada(new SolidesEmpresaFonte(http, e.codigo, e.nome, c), FiltroVaga.todas()));
        }

        // Qualquer empresa com vaga na cidade.
        for (String termo : TERMOS_GUPY_CORUMBA) {
            fontes.add(new FonteMonitorada(new GupyPortalFonte(http, termo, false, c), Filtros.emCorumba()));
        }
        fontes.add(new FonteMonitorada(
                new LinkedInFonte(http, "", LOCAL_LINKEDIN_CORUMBA, false, c, 3), Filtros.emCorumba()));
    }

    private static void adicionarFontesDevRemoto(List<FonteMonitorada> fontes, ClienteHttp http) {
        Categoria c = Categoria.DEV_REMOTO;
        FiltroVaga devJuniorRemoto = Filtros.devJuniorHomeOffice();

        for (Busca b : BUSCAS_GUPY_DEV) {
            fontes.add(new FonteMonitorada(new GupyPortalFonte(http, b.termo, true, c, b.paginas), devJuniorRemoto));
        }

        // O LinkedIn já filtra por "remoto" e por nível "estágio/júnior", mas erra bastante:
        // títulos sem nível só entram se forem de Java; agências e vagas sêniores ficam de fora.
        FiltroVaga filtroLinkedIn = Filtros.devSiteJaFiltrouNivel().e(Filtros.homeOffice()).e(Filtros.recente());
        for (Busca b : BUSCAS_LINKEDIN_DEV) {
            fontes.add(new FonteMonitorada(new LinkedInFonte(http, b.termo, LinkedInFonte.GEO_ID_BRASIL,
                    true, true, DIAS_LINKEDIN_DEV, c, b.paginas), filtroLinkedIn));
        }

        // "java junior" com e sem o filtro "remoto" do LinkedIn (ver BUSCAS_LINKEDIN_JAVA_JUNIOR).
        // Aqui o título precisa dizer o nível (júnior/estágio) e a vaga precisa ser home office.
        for (Busca b : BUSCAS_LINKEDIN_JAVA_JUNIOR) {
            fontes.add(new FonteMonitorada(new LinkedInFonte(http, b.termo, LinkedInFonte.GEO_ID_BRASIL,
                    true, false, DIAS_LINKEDIN_JAVA_JUNIOR, c, b.paginas), devJuniorRemoto));
            fontes.add(new FonteMonitorada(new LinkedInFonte(http, b.termo, LinkedInFonte.GEO_ID_BRASIL,
                    false, false, DIAS_LINKEDIN_JAVA_JUNIOR, c, b.paginas), devJuniorRemoto));
        }

        // Empresas vigiadas: busca pelo nome e aceita só vagas de dev (estágio/júnior) daquela empresa.
        for (EmpresaVigiada e : EMPRESAS_VIGIADAS) {
            fontes.add(new FonteMonitorada(
                    new LinkedInFonte(http, e.termo, LinkedInFonte.GEO_ID_BRASIL, false, c, 2),
                    Filtros.daEmpresa(e.nomes).e(Filtros.devNivelInicial())));
        }

        for (String repo : REPOSITORIOS_GITHUB) {
            fontes.add(new FonteMonitorada(new GitHubVagasFonte(http, repo, c), devJuniorRemoto));
        }

        fontes.add(new FonteMonitorada(new RemotiveFonte(http, c),
                devJuniorRemoto.e(Filtros.disponivelNoBrasil())));
    }

    /** Um termo de busca e quantas páginas de resultado ler. */
    static final class Busca {
        final String termo;
        final int paginas;

        Busca(String termo, int paginas) {
            this.termo = termo;
            this.paginas = paginas;
        }
    }

    /** Empresa vigiada no LinkedIn: termo de busca + nomes que valem como "a mesma empresa". */
    static final class EmpresaVigiada {
        final String termo;
        final String[] nomes;

        EmpresaVigiada(String termo, String... nomes) {
            this.termo = termo;
            this.nomes = nomes;
        }
    }

    /** Empresa acompanhada: código na plataforma de vagas + nome exibido. */
    static final class Empresa {
        final String codigo;
        final String nome;

        Empresa(String codigo, String nome) {
            this.codigo = codigo;
            this.nome = nome;
        }
    }
}
