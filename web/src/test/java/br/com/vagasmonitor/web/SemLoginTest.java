package br.com.vagasmonitor.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** Modo sem login (uso só no próprio PC). */
@SpringBootTest(properties = {
        "vagas.sem-login=true",
        "server.address=127.0.0.1",
        "vagas.pasta-dados=build/dados-teste-sem-login",
        "spring.datasource.url=jdbc:h2:mem:semlogin;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class SemLoginTest {

    @Autowired
    MockMvc mvc;

    @Test
    void paginasAbremSemLogin() throws Exception {
        for (String pagina : new String[] {"/vagas/corumba", "/vagas/dev", "/vagas/whatsapp", "/vagas/favoritas",
                "/sites", "/status"}) {
            mvc.perform(get(pagina)).andExpect(status().isOk());
        }
    }

    @Test
    void naoMostraBotaoSairNemTelaDeLogin() throws Exception {
        mvc.perform(get("/vagas/corumba"))
                .andExpect(content().string(Matchers.not(Matchers.containsString("/sair"))));
        mvc.perform(get("/entrar")).andExpect(redirectedUrl("/"));
    }

    @Test
    void acessoPorOutroEnderecoEhBloqueado() throws Exception {
        // Simula um site malicioso que aponta o próprio domínio para 127.0.0.1 (DNS rebinding).
        mvc.perform(get("/vagas/corumba").header("Host", "site-malicioso.com")).andExpect(status().isForbidden());
    }

    @Test
    void protecaoCsrfContinuaLigada() throws Exception {
        mvc.perform(post("/whatsapp/apagar")).andExpect(status().isForbidden());
        mvc.perform(post("/whatsapp/texto").with(csrf()).param("texto", "Vaga de teste: vendedor, enviar currículo rh@x.com"))
                .andExpect(redirectedUrl("/vagas/whatsapp"));
    }
}
