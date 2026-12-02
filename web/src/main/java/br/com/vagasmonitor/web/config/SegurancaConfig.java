package br.com.vagasmonitor.web.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Regras de acesso: tudo exige login, exceto a própria tela de login e os
 * arquivos de estilo. Inclui "lembrar de mim" por 30 dias e cabeçalhos que
 * protegem contra ataques comuns de navegador.
 * <p>
 * Modo sem login (VAGAS_SEM_LOGIN=true): para uso só no próprio PC. O site se
 * recusa a ligar assim se estiver aberto para a rede ou a internet.
 */
@Configuration
public class SegurancaConfig {

    private static final Duration LEMBRAR_POR = Duration.ofDays(30);

    /** Política que só permite carregar arquivos do próprio site (sem scripts de terceiros). */
    private static final String POLITICA_CONTEUDO = "default-src 'self'; img-src 'self' data:; "
            + "style-src 'self'; script-src 'self'; object-src 'none'; base-uri 'self'; "
            + "form-action 'self'; frame-ancestors 'none'";

    @Bean
    PasswordEncoder codificadorDeSenha() {
        return new BCryptPasswordEncoder(12);
    }

    /** Um único usuário, definido nas variáveis VAGAS_USUARIO e VAGAS_SENHA. A senha é guardada só criptografada. */
    @Bean
    UserDetailsService usuarios(PropriedadesVagas props, PasswordEncoder codificador) {
        if (props.semLogin()) {
            return new InMemoryUserDetailsManager(); // modo sem login: não há usuários
        }
        return new InMemoryUserDetailsManager(User.withUsername(props.usuario())
                .password(codificador.encode(props.senha()))
                .roles("DONO")
                .build());
    }

    @Bean
    SecurityFilterChain regras(HttpSecurity http, BloqueioDeLogin bloqueio, PropriedadesVagas props,
                               UserDetailsService usuarios,
                               @Value("${server.address:}") String enderecoDoServidor) throws Exception {
        http.headers(cabecalhos -> cabecalhos
                .contentSecurityPolicy(csp -> csp.policyDirectives(POLITICA_CONTEUDO))
                .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                .frameOptions(f -> f.deny()));

        if (props.semLogin()) {
            // Sem login só é seguro se ninguém de fora do PC consegue abrir o site.
            if (!somenteEstePc(enderecoDoServidor)) {
                throw new IllegalStateException("VAGAS_SEM_LOGIN=true só é permitido com o site restrito ao "
                        + "próprio PC (server.address=127.0.0.1). Endereço atual: '" + enderecoDoServidor + "'");
            }
            http.authorizeHttpRequests(acesso -> acesso.anyRequest().permitAll())
                    // Só atende quem acessou como "localhost": bloqueia o truque de "DNS rebinding",
                    // em que um site malicioso tenta ler páginas do seu PC pelo navegador.
                    .addFilterBefore(new OncePerRequestFilter() {
                        @Override
                        protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp,
                                                        FilterChain cadeia) throws ServletException, IOException {
                            if (!somenteEstePc(req.getServerName())) {
                                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                                return;
                            }
                            cadeia.doFilter(req, resp);
                        }
                    }, UsernamePasswordAuthenticationFilter.class);
            return http.build();
        }

        String chaveLembrar = chaveLembrar(props.pastaDados());
        http
                .authorizeHttpRequests(acesso -> acesso
                        .requestMatchers("/entrar", "/css/**", "/icone.svg", "/error").permitAll()
                        .anyRequest().authenticated())
                .formLogin(login -> login
                        .loginPage("/entrar")
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/entrar?erro")
                        .permitAll())
                .logout(sair -> sair
                        .logoutUrl("/sair")
                        .logoutSuccessUrl("/entrar?saiu")
                        .deleteCookies("JSESSIONID", "remember-me"))
                .rememberMe(lembrar -> lembrar
                        .key(chaveLembrar)
                        .rememberMeParameter("lembrar")
                        .tokenValiditySeconds((int) LEMBRAR_POR.toSeconds())
                        .userDetailsService(usuarios))
                .sessionManagement(sessao -> sessao.sessionFixation(f -> f.newSession()))
                .addFilterBefore(bloqueio.filtro(), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** O servidor só aceita conexões do próprio computador? (vazio = aceita de qualquer rede) */
    static boolean somenteEstePc(String endereco) {
        return "127.0.0.1".equals(endereco) || "localhost".equalsIgnoreCase(endereco)
                || "::1".equals(endereco) || "[::1]".equals(endereco);
    }

    /**
     * Chave secreta do "lembrar de mim". Fica salva em arquivo para os logins
     * continuarem válidos depois de reiniciar o servidor.
     */
    private static String chaveLembrar(Path pastaDados) throws IOException {
        Path arquivo = pastaDados.resolve("chave-lembrar");
        if (Files.exists(arquivo)) {
            return Files.readString(arquivo).trim();
        }
        Files.createDirectories(pastaDados);
        byte[] aleatorio = new byte[32];
        new SecureRandom().nextBytes(aleatorio);
        String chave = HexFormat.of().formatHex(aleatorio);
        Files.writeString(arquivo, chave);
        return chave;
    }
}
