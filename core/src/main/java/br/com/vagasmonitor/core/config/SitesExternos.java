package br.com.vagasmonitor.core.config;

import static br.com.vagasmonitor.core.modelo.Categoria.CORUMBA;
import static br.com.vagasmonitor.core.modelo.Categoria.DEV_REMOTO;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Atalhos para buscas prontas em outros sites de vagas (aba "Mais sites"). */
public final class SitesExternos {

    private SitesExternos() { }

    public static List<SiteExterno> todos() {
        return LISTA;
    }

    private static final List<SiteExterno> LISTA = Collections.unmodifiableList(Arrays.asList(
            // ----- Corumbá-MS -----
            new SiteExterno("LHG Mining", "Página oficial de vagas da mineradora (Gupy)",
                    "https://lhgmining.gupy.io/", CORUMBA),
            new SiteExterno("Vetorial", "Página oficial de vagas da Vetorial (Sólides)",
                    "https://vetorial.vagas.solides.com.br/", CORUMBA),
            new SiteExterno("Glassdoor", "Vagas em Corumbá",
                    "https://www.glassdoor.com.br/Job/jobs.htm?sc.keyword=Corumb%C3%A1%20MS", CORUMBA),
            new SiteExterno("Indeed", "Vagas em Corumbá-MS",
                    "https://br.indeed.com/jobs?l=Corumb%C3%A1%2C+MS", CORUMBA),
            new SiteExterno("LinkedIn", "Todas as vagas em Corumbá-MS",
                    "https://www.linkedin.com/jobs/search/?location=Corumb%C3%A1%2C%20Mato%20Grosso%20do%20Sul%2C%20Brasil",
                    CORUMBA),
            new SiteExterno("Vagas.com", "Vagas em Corumbá-MS",
                    "https://www.vagas.com.br/vagas-em-corumba-ms", CORUMBA),
            new SiteExterno("Catho", "Vagas em Corumbá-MS",
                    "https://www.catho.com.br/vagas/corumba-ms/", CORUMBA),
            new SiteExterno("InfoJobs", "Vagas em Corumbá-MS",
                    "https://www.infojobs.com.br/empregos-em-corumba,-ms.aspx", CORUMBA),
            new SiteExterno("BNE", "Banco Nacional de Empregos — Corumbá",
                    "https://www.bne.com.br/vagas-de-emprego-em-corumba-ms", CORUMBA),
            new SiteExterno("Casa do Trabalhador (Funtrab)", "Vagas do Governo de MS / SINE",
                    "https://www.funtrab.ms.gov.br/", CORUMBA),

            // ----- Dev júnior / estágio home office -----
            new SiteExterno("Glassdoor", "Desenvolvedor júnior remoto",
                    "https://www.glassdoor.com.br/Job/jobs.htm?sc.keyword=desenvolvedor%20junior%20remoto", DEV_REMOTO),
            new SiteExterno("LinkedIn", "Dev — remoto, estágio e júnior (Brasil)",
                    "https://www.linkedin.com/jobs/search/?keywords=desenvolvedor&location=Brasil&f_WT=2&f_E=1%2C2",
                    DEV_REMOTO),
            new SiteExterno("Indeed", "Desenvolvedor júnior remoto",
                    "https://br.indeed.com/jobs?q=desenvolvedor+junior&l=Remoto", DEV_REMOTO),
            new SiteExterno("Gupy", "Desenvolvedor júnior — remoto",
                    "https://portal.gupy.io/job-search/term=desenvolvedor%20junior&workplaceTypes%5B%5D=remote",
                    DEV_REMOTO),
            new SiteExterno("Programathor", "Vagas de programação remotas",
                    "https://programathor.com.br/jobs-remote", DEV_REMOTO),
            new SiteExterno("GeekHunter", "Vagas de tecnologia",
                    "https://www.geekhunter.com.br/vagas", DEV_REMOTO),
            new SiteExterno("Remotar", "Vagas remotas no Brasil",
                    "https://remotar.com.br/search/jobs?q=junior", DEV_REMOTO),
            new SiteExterno("CIEE", "Estágios (inclusive remotos)",
                    "https://portal.ciee.org.br/", DEV_REMOTO),
            new SiteExterno("Nube", "Estágios e aprendizes",
                    "https://www.nube.com.br/", DEV_REMOTO)
    ));
}
