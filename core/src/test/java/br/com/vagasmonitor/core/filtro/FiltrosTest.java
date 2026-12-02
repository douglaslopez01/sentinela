package br.com.vagasmonitor.core.filtro;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Modalidade;
import br.com.vagasmonitor.core.modelo.Vaga;

public class FiltrosTest {

    private static Vaga vaga(String titulo, String local, Modalidade modalidade) {
        return Vaga.builder().fonte("teste").idExterno(titulo).titulo(titulo).empresa("X")
                .local(local).modalidade(modalidade).categoria(Categoria.DEV_REMOTO)
                .url("https://exemplo.com").build();
    }

    private static boolean devRemoto(String titulo) {
        return Filtros.devJuniorHomeOffice().aceita(vaga(titulo, "", Modalidade.REMOTO));
    }

    @Test
    public void aceitaVagasDeEntradaEmDev() {
        assertTrue(devRemoto("Desenvolvedor Full Stack - Junior"));
        assertTrue(devRemoto("Pessoa Desenvolvedora Android Júnior"));
        assertTrue(devRemoto("Estágio em Desenvolvimento de Software"));
        assertTrue(devRemoto("Estagiário de TI"));
        assertTrue(devRemoto("Analista de Sistemas (Desenvolvedor Java) Jr"));
        assertTrue(devRemoto("AZZAS | Desenvolvedor FullStack I | Labs"));
        assertTrue(devRemoto("Junior Software Engineer"));
        assertTrue(devRemoto("[Remoto] Back-end Node.js · Júnior"));
    }

    @Test
    public void recusaVagasExperientes() {
        assertFalse(devRemoto("Desenvolvedor Node Sênior"));
        assertFalse(devRemoto("PESSOA DESENVOLVEDORA PL Golang"));
        assertFalse(devRemoto("Desenvolvedor Java Pleno"));
        assertFalse(devRemoto("Tech Lead Júnior?"));
        assertFalse(devRemoto("Desenvolvedor Full Stack II"));
    }

    @Test
    public void recusaVagasForaDaAreaOuPresenciais() {
        assertFalse(devRemoto("Atendente Júnior"));
        assertFalse(devRemoto("Auxiliar Administrativo - Estágio"));
        assertFalse(Filtros.devJuniorHomeOffice()
                .aceita(vaga("Desenvolvedor Júnior", "São Paulo", Modalidade.PRESENCIAL)));
        assertFalse(Filtros.devJuniorHomeOffice()
                .aceita(vaga("Desenvolvedor Júnior", "São Paulo", Modalidade.HIBRIDO)));
    }

    // Títulos reais que apareciam no painel Dev antes do filtro ficar mais rígido.
    @Test
    public void recusaDesenvolvimentoQueNaoEhDeSoftware() {
        assertFalse(devRemoto("Estágio de Desenvolvimento Imobiliário"));
        assertFalse(devRemoto("Estágio de Desenvolvimento Imobiliário - RJ"));
        assertFalse(devRemoto("Estagiário Pesquisa & Desenvolvimento - Orgânicos"));
        assertFalse(devRemoto("Estágio em Desenvolvimento de Produtos - PDT"));
        assertFalse(devRemoto("Analista de Suporte Sistemas Junior"));
        assertFalse(devRemoto("Estágio em Governança de TI | Trabalho remoto"));
        assertFalse(devRemoto("Estagiário(a) - Privacidade de Dados"));
        assertFalse(devRemoto("Consultor(a) SAP Analytics Cloud BI/Planning - Júnior/Pleno"));
        assertFalse(devRemoto("Trainee em Controladoria e Sistemas"));
        assertTrue(devRemoto("Estágio com ênfase em Banco de Dados"));
    }

    @Test
    public void aceitaDesenvolvimentoDeSoftwareMesmoComPalavraDeOutraArea() {
        assertTrue(devRemoto("Estágio em Desenvolvimento de Software - Financeiro"));
        assertTrue(devRemoto("Desenvolvedor Java Júnior - Logística"));
        assertTrue(devRemoto("Estágio em Desenvolvimento"));
    }

    @Test
    public void aceitaJuniorPlenoEEarlyCareer() {
        assertTrue(devRemoto("Developer ASP.NET/C# Junior/Pleno - Dimensa"));
        assertTrue(devRemoto("Software Engineer, Early Career"));
        assertFalse(devRemoto("Desenvolvedor Java Pleno/Sênior"));
    }

    @Test
    public void linkedInAceitaSemNivelSoSeForJava() {
        FiltroVaga f = Filtros.devSiteJaFiltrouNivel();
        assertTrue(f.aceita(vaga("Desenvolvedor Java", "", Modalidade.REMOTO)));
        assertTrue(f.aceita(vaga("Java Developer", "", Modalidade.REMOTO)));
        assertTrue(f.aceita(vaga("Estagiário(a) em Tecnologia", "", Modalidade.REMOTO)));
        assertFalse(f.aceita(vaga("Desenvolvedor C++", "", Modalidade.REMOTO)));
        assertFalse(f.aceita(vaga("Full Stack Web Developer", "", Modalidade.REMOTO)));
        assertFalse(f.aceita(vaga("Desenvolvedor Java Pleno", "", Modalidade.REMOTO)));
        // Anúncios em massa de agência
        assertFalse(f.aceita(vaga("Java Backend Engineer (AWS) - Remote Work | REF#302839", "", Modalidade.REMOTO)));
        assertFalse(f.aceita(vaga("Go Engineer - Remote Work | REF#308540", "", Modalidade.REMOTO)));
        // "Remote Work" sem nível = anúncio de agência, normalmente para experientes
        assertFalse(f.aceita(vaga("Backend Engineer (Java) - Remote Work", "", Modalidade.REMOTO)));
        assertTrue(f.aceita(vaga("Junior Java Developer - Remote Work", "", Modalidade.REMOTO)));
    }

    // Vagas júnior/estágio REAIS que o diagnóstico de 01/12/2026 mostrou sendo recusadas sem motivo.
    @Test
    public void aceitaVagasDeEntradaQueEstavamFicandoDeFora() {
        assertTrue(devRemoto("Estagiário(a) de Inteligência Artificial / Vibe Coding"));
        assertTrue(devRemoto("Estágio em Aprendizado de Máquina"));
        assertTrue(devRemoto("Intern - IT System Development"));
        assertTrue(devRemoto("Associate Software Engineer, PWD"));
        assertTrue(devRemoto("Java Analista de Aplicação/Suporte | Junior (Remote)"));
        // Continuam de fora: suporte sem software, vendas em inglês, nível "especialista I"
        assertFalse(devRemoto("Analista de Suporte Sistemas Junior"));
        assertFalse(devRemoto("Junior Business Development Representative (BDR III)"));
        assertFalse(devRemoto("Pessoa Engenheira de Software Especialista I Java/Kotlin"));
    }

    @Test
    public void gupyEGitHubAceitamVagasAbertasHaMeses() {
        long agora = System.currentTimeMillis();
        long dia = 24L * 60 * 60 * 1000;
        FiltroVaga f = Filtros.devJuniorHomeOffice();
        // Ainda aberta na Gupy, publicada há 200 dias (antes era recusada pelo limite de 90)
        assertTrue(f.aceita(vagaDaFonte("Gupy", "Desenvolvedor Júnior", agora - 200 * dia)));
        // Issue aberta no GitHub há 160 dias
        assertTrue(f.aceita(vagaDaFonte("GitHub · backend-br/vagas", "[Remoto] Developer ASP.NET/C# Junior/Pleno", agora - 160 * dia)));
        // Limites continuam valendo
        assertFalse(f.aceita(vagaDaFonte("Gupy", "Desenvolvedor BackEnd Java Jr", agora - 800 * dia)));
        assertFalse(f.aceita(vagaDaFonte("Remotive", "Junior Developer", agora - 120 * dia)));
    }

    private static Vaga vagaDaFonte(String fonte, String titulo, long publicadaEm) {
        return Vaga.builder().fonte(fonte).idExterno(titulo).titulo(titulo).empresa("X").local("")
                .modalidade(Modalidade.REMOTO).categoria(Categoria.DEV_REMOTO).url("https://exemplo.com")
                .publicadaEm(publicadaEm).build();
    }

    @Test
    public void empresasVigiadasAceitamQualquerModalidadeMasSoDevDeEntrada() {
        FiltroVaga luizalabs = Filtros.daEmpresa("Luizalabs", "Magalu").e(Filtros.devNivelInicial());
        Vaga presencial = Vaga.builder().fonte("teste").idExterno("1").titulo("Desenvolvedor Júnior").empresa("Luizalabs")
                .local("São Paulo").modalidade(Modalidade.PRESENCIAL).categoria(Categoria.DEV_REMOTO)
                .url("https://exemplo.com").build();
        assertTrue(luizalabs.aceita(presencial));
        assertFalse(luizalabs.aceita(vaga("Desenvolvedor(a) Back-end Sênior - Listas Magalu", "", Modalidade.REMOTO)));
        assertFalse(luizalabs.aceita(vaga("ANALISTA DE WEB ANALYTICS JR", "", Modalidade.REMOTO)));
        // Outra empresa com o mesmo cargo não entra
        Vaga outra = Vaga.builder().fonte("teste").idExterno("2").titulo("Desenvolvedor Júnior").empresa("Luuna Sleep")
                .local("").modalidade(Modalidade.REMOTO).categoria(Categoria.DEV_REMOTO).url("https://exemplo.com").build();
        assertFalse(luizalabs.aceita(outra));
        assertFalse(Filtros.daEmpresa("Gazin").e(Filtros.devNivelInicial()).aceita(outra));
    }

    @Test
    public void descartaVagasPublicadasHaMaisDe90Dias() {
        long agora = System.currentTimeMillis();
        long dia = 24L * 60 * 60 * 1000;
        assertTrue(Filtros.publicacaoRecente(agora - 10 * dia, agora));
        assertTrue(Filtros.publicacaoRecente(0, agora)); // data desconhecida
        assertFalse(Filtros.publicacaoRecente(agora - 120 * dia, agora));

        Vaga antiga = Vaga.builder().fonte("teste").idExterno("1").titulo("Desenvolvedor BackEnd Java Jr").empresa("X")
                .local("").modalidade(Modalidade.REMOTO).categoria(Categoria.DEV_REMOTO).url("https://exemplo.com")
                .publicadaEm(agora - 800 * dia).build();
        assertFalse(Filtros.devJuniorHomeOffice().aceita(antiga));
    }

    @Test
    public void reconheceJavaENivel() {
        assertTrue(Filtros.citaJava("DESENVOLVEDOR JAVA JR/ TRAINEE (Micro Serviços)"));
        assertTrue(Filtros.citaJava("Back-end Spring Boot Júnior"));
        assertFalse(Filtros.citaJava("Desenvolvedor JavaScript Júnior"));
        assertFalse(Filtros.citaJava("Desenvolvedor Python"));

        assertTrue("estagio".equals(Filtros.nivel("Estagiário(a) de Desenvolvimento")));
        assertTrue("estagio".equals(Filtros.nivel("Software Engineer, Internship - 2027")));
        assertTrue("junior".equals(Filtros.nivel("Dev java junior - DB1")));
        assertTrue("junior".equals(Filtros.nivel("DESENVOLVEDOR JAVA JR/ TRAINEE (Micro Serviços)")));
        assertTrue("junior".equals(Filtros.nivel("Desenvolvedor Back-end Jr | .NET")));
        assertTrue("".equals(Filtros.nivel("Desenvolvedor Java")));
    }

    @Test
    public void filtraCorumbaDeMatoGrossoDoSul() {
        FiltroVaga f = Filtros.emCorumba();
        assertTrue(f.aceita(vaga("Atendente de Farmácia", "Corumbá - Mato Grosso do Sul", Modalidade.PRESENCIAL)));
        assertTrue(f.aceita(vaga("Mecânico", "Corumbá, Mato Grosso do Sul, Brazil", Modalidade.PRESENCIAL)));
        assertTrue(f.aceita(vaga("Operador", "Ladário - MS", Modalidade.PRESENCIAL)));
        assertFalse(f.aceita(vaga("Instrutor - Cocalzinho/Corumbá de Goiás", "Anápolis - Goiás", Modalidade.PRESENCIAL)));
        assertFalse(f.aceita(vaga("Vendedor", "Campo Grande - MS", Modalidade.PRESENCIAL)));
    }

    @Test
    public void disponibilidadeNoBrasil() {
        FiltroVaga f = Filtros.disponivelNoBrasil();
        assertTrue(f.aceita(vaga("Dev", "Worldwide", Modalidade.REMOTO)));
        assertTrue(f.aceita(vaga("Dev", "LATAM", Modalidade.REMOTO)));
        assertTrue(f.aceita(vaga("Dev", "Brazil, Argentina", Modalidade.REMOTO)));
        assertFalse(f.aceita(vaga("Dev", "USA only", Modalidade.REMOTO)));
        assertFalse(f.aceita(vaga("Dev", "Europe", Modalidade.REMOTO)));
    }
}
