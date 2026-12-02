package br.com.vagasmonitor.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Modalidade;
import br.com.vagasmonitor.core.modelo.Vaga;
import br.com.vagasmonitor.web.dados.VagaServico;

/**
 * Testa o site sem internet: segurança do login, páginas e envio de vagas do WhatsApp.
 * A busca automática fica desligada (intervalo enorme e atraso inicial irrelevante no teste).
 */
@SpringBootTest(properties = {
        "vagas.usuario=teste",
        "vagas.senha=senha-de-teste-123",
        "vagas.pasta-dados=build/dados-teste",
        "vagas.comando-tesseract=comando-que-nao-existe",
        "spring.datasource.url=jdbc:h2:mem:teste;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class SiteTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    VagaServico vagas;

    @Test
    void semLoginRedirecionaParaTelaDeEntrar() throws Exception {
        mvc.perform(get("/vagas/corumba"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/entrar"));
    }

    @Test
    void printSemLoginNaoEhEntregue() throws Exception {
        mvc.perform(get("/print").param("id", "x")).andExpect(status().is3xxRedirection());
    }

    @Test
    void loginComSenhaCertaEErrada() throws Exception {
        mvc.perform(formLogin("/entrar").user("teste").password("senha-de-teste-123"))
                .andExpect(redirectedUrl("/"));
        mvc.perform(formLogin("/entrar").user("teste").password("errada"))
                .andExpect(redirectedUrl("/entrar?erro"));
    }

    @Test
    void cabecalhosDeSegurancaPresentes() throws Exception {
        mvc.perform(get("/entrar"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().exists("Content-Security-Policy"));
    }

    @Test
    void formularioSemTokenCsrfEhRecusado() throws Exception {
        mvc.perform(post("/whatsapp/apagar").with(user("teste"))).andExpect(status().isForbidden());
    }

    @Test
    void paginasAbremLogado() throws Exception {
        for (String pagina : new String[] {"/vagas/corumba", "/vagas/dev", "/vagas/whatsapp", "/vagas/favoritas",
                "/vagas/candidaturas", "/sites", "/status"}) {
            mvc.perform(get(pagina).with(user("teste"))).andExpect(status().isOk());
        }
    }

    @Test
    void textoDoWhatsAppViraVagaUmaVezSo() throws Exception {
        String texto = "VAGA URGENTE\nGarçom\nRestaurante no centro de Corumbá. Tratar (67) 99700-1122";
        mvc.perform(post("/whatsapp/texto").with(user("teste")).with(csrf())
                        .param("texto", texto).param("origem", "Vagas Corumbá"))
                .andExpect(flash().attribute("mensagem", "Vaga salva na aba WhatsApp."));
        mvc.perform(post("/whatsapp/texto").with(user("teste")).with(csrf()).param("texto", texto))
                .andExpect(flash().attribute("mensagem", "Essa vaga já estava salva."));

        assertThat(vagas.listar(Categoria.WHATSAPP))
                .anySatisfy(v -> assertThat(v.getTitulo()).isEqualTo("Vaga: Garçom"));
        mvc.perform(get("/vagas/whatsapp").with(user("teste")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vaga: Garçom")));
    }

    @Test
    void jaMeCandidateiTiraDaBuscaEGuardaEmCandidaturas() throws Exception {
        Vaga vaga = Vaga.builder().fonte("Gupy").idExterno("cand-1").titulo("Desenvolvedor Java Júnior")
                .empresa("Empresa Teste").local("Remoto").modalidade(Modalidade.REMOTO)
                .categoria(Categoria.DEV_REMOTO).url("https://exemplo.com/vaga").build();
        vagas.salvarResultado(List.of(vaga));
        assertThat(vagas.listar(Categoria.DEV_REMOTO)).anySatisfy(v -> assertThat(v.getId()).isEqualTo(vaga.getId()));

        mvc.perform(post("/candidatura").with(user("teste")).with(csrf())
                        .param("id", vaga.getId()).param("voltar", "dev"))
                .andExpect(redirectedUrl("/vagas/dev"))
                .andExpect(flash().attribute("mensagem", "Vaga movida para a aba Candidaturas. Boa sorte!"));
        assertThat(vagas.listar(Categoria.DEV_REMOTO)).noneSatisfy(v -> assertThat(v.getId()).isEqualTo(vaga.getId()));
        assertThat(vagas.candidatadas()).anySatisfy(v -> assertThat(v.getId()).isEqualTo(vaga.getId()));

        // A próxima busca encontra a mesma vaga, mas ela continua fora da aba Dev.
        vagas.salvarResultado(List.of(vaga));
        assertThat(vagas.listar(Categoria.DEV_REMOTO)).noneSatisfy(v -> assertThat(v.getId()).isEqualTo(vaga.getId()));
        mvc.perform(get("/vagas/candidaturas").with(user("teste")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Desenvolvedor Java Júnior")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Desfazer")));

        // Desfazer: volta para a busca.
        mvc.perform(post("/candidatura").with(user("teste")).with(csrf())
                        .param("id", vaga.getId()).param("voltar", "candidaturas"))
                .andExpect(redirectedUrl("/vagas/candidaturas"));
        assertThat(vagas.listar(Categoria.DEV_REMOTO)).anySatisfy(v -> assertThat(v.getId()).isEqualTo(vaga.getId()));
        assertThat(vagas.candidatadas()).noneSatisfy(v -> assertThat(v.getId()).isEqualTo(vaga.getId()));
    }

    @Test
    void arquivoQueNaoEhImagemEhRecusado() throws Exception {
        MockMultipartFile falso = new MockMultipartFile("arquivo", "vaga.jpg", "image/jpeg",
                "<script>alert(1)</script>".getBytes());
        mvc.perform(multipart("/whatsapp/print").file(falso).with(user("teste")).with(csrf()))
                .andExpect(flash().attribute("mensagem", "Envie uma imagem JPG, PNG ou WEBP."));
    }

    @Test
    void printSemTesseractAindaEhSalvo() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0, 0, 0, 0};
        MockMultipartFile imagem = new MockMultipartFile("arquivo", "print.png", "image/png", png);
        mvc.perform(multipart("/whatsapp/print").file(imagem).with(user("teste")).with(csrf()))
                .andExpect(flash().attribute("mensagem", "Print salvo, mas não foi possível ler o texto dele."));
    }
}
