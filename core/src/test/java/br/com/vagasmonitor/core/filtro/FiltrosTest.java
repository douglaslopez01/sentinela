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
