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

    static final List<String> TERMOS_GUPY_DEV = Arrays.asList(
            "desenvolvedor junior", "desenvolvedora junior", "programador junior",
            "estágio desenvolvimento", "estágio ti", "estagiário desenvolvedor",
            "front-end junior", "back-end junior", "analista de sistemas junior");

    /** Poucos termos de propósito: o LinkedIn bloqueia quem faz muitas buscas seguidas. */
    static final List<String> TERMOS_LINKEDIN_DEV = Arrays.asList(
            "desenvolvedor", "programador", "estágio desenvolvimento");

    /** Repositórios do GitHub onde a comunidade brasileira publica vagas de TI. */
    static final List<String> REPOSITORIOS_GITHUB = Arrays.asList(
            "backend-br/vagas", "frontendbr/vagas", "react-brasil/vagas",
            "androiddevbr/vagas", "qa-brasil/vagas");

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

        for (String termo : TERMOS_GUPY_DEV) {
            fontes.add(new FonteMonitorada(new GupyPortalFonte(http, termo, true, c), devJuniorRemoto));
        }

        // O LinkedIn já filtra por "remoto" e por nível "estágio/júnior";
        // aqui só garantimos que é da área de dev e não é vaga sênior.
        FiltroVaga filtroLinkedIn = Filtros.areaDev().e(Filtros.semNivelExperiente()).e(Filtros.homeOffice());
        for (String termo : TERMOS_LINKEDIN_DEV) {
            fontes.add(new FonteMonitorada(new LinkedInFonte(http, termo, LinkedInFonte.GEO_ID_BRASIL, true, c, 2), filtroLinkedIn));
        }

        for (String repo : REPOSITORIOS_GITHUB) {
            fontes.add(new FonteMonitorada(new GitHubVagasFonte(http, repo, c), devJuniorRemoto));
        }

        fontes.add(new FonteMonitorada(new RemotiveFonte(http, c),
                devJuniorRemoto.e(Filtros.disponivelNoBrasil())));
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
