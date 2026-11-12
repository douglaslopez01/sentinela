package br.com.vagasmonitor.core.filtro;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DetectorDeVagaTest {

    @Test
    public void reconheceAnunciosTipicosDeGrupo() {
        assertTrue(DetectorDeVaga.pareceVaga(
                "*VAGA* para Vendedor(a)\nRequisitos: experiência com vendas\nEnviar currículo: rh@loja.com.br"));
        assertTrue(DetectorDeVaga.pareceVaga("Contrata-se pedreiro em Corumbá. Tratar (67) 99999-1234"));
        assertTrue(DetectorDeVaga.pareceVaga("🚨 VAGA: Auxiliar de cozinha, tratar 67 98888-7777"));
        assertTrue(DetectorDeVaga.pareceVaga(
                "ESTAMOS CONTRATANDO\nCargo: Motorista\nCNH D\nSalário + benefícios"));
    }

    @Test
    public void ignoraConversaComum() {
        assertFalse(DetectorDeVaga.pareceVaga("Bom dia grupo!"));
        assertFalse(DetectorDeVaga.pareceVaga("Alguém sabe de vaga de motorista?"));
        assertFalse(DetectorDeVaga.pareceVaga("Obrigado, consegui!"));
        assertFalse(DetectorDeVaga.pareceVaga(""));
        assertFalse(DetectorDeVaga.pareceVaga(null));
    }

    @Test
    public void extraiTituloDoCargo() {
        assertEquals("Vaga: Vendedor(a)", DetectorDeVaga.titulo("*VAGA* para Vendedor(a)\nRequisitos: x"));
        assertEquals("Vaga: Motorista", DetectorDeVaga.titulo("ESTAMOS CONTRATANDO\nCargo: Motorista\nCNH D"));
        assertEquals("Vaga: Pedreiro em Corumbá", DetectorDeVaga.titulo("Contrata-se pedreiro em Corumbá. Tratar 67..."));
        assertEquals("OPORTUNIDADE", DetectorDeVaga.titulo("🔥 OPORTUNIDADE 🔥\nenviar currículo"));
    }

    @Test
    public void ignoraCabecalhoGenericoEUsaOCargo() {
        // Texto lido de um print real de teste (OCR)
        assertEquals("Vaga: Desenvolvedor Júnior Java", DetectorDeVaga.titulo(
                "VAGA HOME OFFICE\nDesenvolvedor Júnior Java\n100% remoto\nRequisitos:\n- Java e SQL básico"));
        assertEquals("Vaga: Auxiliar de Logística", DetectorDeVaga.titulo(
                "ESTAMOS CONTRATA\nCargo: Auxiliar de Logística\nLocal: Corumbá - MS\nRequisitos:"));
        assertEquals("Vaga: Garçom", DetectorDeVaga.titulo("VAGA URGENTE\nGarçom\nTratar 67 99999-0000"));
        assertEquals("Vaga: Recepcionista", DetectorDeVaga.titulo("Vaga de emprego: Recepcionista"));
    }

    @Test
    public void identificaCorumba() {
        assertTrue(DetectorDeVaga.citaCorumba("Vaga em CORUMBÁ-MS"));
        assertTrue(DetectorDeVaga.citaCorumba("loja em Ladário"));
        assertFalse(DetectorDeVaga.citaCorumba("Corumbá de Goiás"));
        assertFalse(DetectorDeVaga.citaCorumba("Campo Grande"));
    }
}
