package br.com.vagasmonitor.web.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;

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

/**
 * Regras de acesso: tudo exige login, exceto a própria tela de login e os
 * arquivos de estilo. Inclui "lembrar de mim" por 30 dias e cabeçalhos que
 * protegem contra ataques comuns de navegador.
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
        return new InMemoryUserDetailsManager(User.withUsername(props.usuario())
                .password(codificador.encode(props.senha()))
                .roles("DONO")
                .build());
    }

    @Bean
    SecurityFilterChain regras(HttpSecurity http, BloqueioDeLogin bloqueio, PropriedadesVagas props,
                               UserDetailsService usuarios) throws Exception {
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
                .headers(cabecalhos -> cabecalhos
                        .contentSecurityPolicy(csp -> csp.policyDirectives(POLITICA_CONTEUDO))
                        .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                        .frameOptions(f -> f.deny()))
                .addFilterBefore(bloqueio.filtro(), UsernamePasswordAuthenticationFilter.class);
        return http.build();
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
