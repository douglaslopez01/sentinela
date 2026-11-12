package br.com.vagasmonitor.web.config;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Proteção contra quem tenta adivinhar a senha: depois de
 * {@value #MAX_TENTATIVAS} erros seguidos, o endereço (IP) fica bloqueado
 * por {@link #TEMPO_BLOQUEIO}.
 */
@Component
public class BloqueioDeLogin {

    static final int MAX_TENTATIVAS = 5;
    static final Duration TEMPO_BLOQUEIO = Duration.ofMinutes(15);

    private final Map<String, Registro> porIp = new ConcurrentHashMap<>();
    private final Clock relogio;

    public BloqueioDeLogin() {
        this(Clock.systemUTC());
    }

    BloqueioDeLogin(Clock relogio) {
        this.relogio = relogio;
    }

    public boolean bloqueado(String ip) {
        Registro r = porIp.get(ip);
        return r != null && r.bloqueadoAte != null && relogio.instant().isBefore(r.bloqueadoAte);
    }

    void registrarErro(String ip) {
        porIp.compute(ip, (chave, atual) -> {
            Registro r = atual == null || atual.expirado(relogio.instant()) ? new Registro() : atual;
            r.erros++;
            if (r.erros >= MAX_TENTATIVAS) {
                r.bloqueadoAte = relogio.instant().plus(TEMPO_BLOQUEIO);
            }
            return r;
        });
    }

    void registrarAcerto(String ip) {
        porIp.remove(ip);
    }

    @EventListener
    public void aoErrarSenha(AuthenticationFailureBadCredentialsEvent evento) {
        String ip = ipDe(evento.getAuthentication().getDetails());
        if (ip != null) {
            registrarErro(ip);
        }
    }

    @EventListener
    public void aoEntrar(AuthenticationSuccessEvent evento) {
        String ip = ipDe(evento.getAuthentication().getDetails());
        if (ip != null) {
            registrarAcerto(ip);
        }
    }

    private static String ipDe(Object detalhes) {
        return detalhes instanceof WebAuthenticationDetails web ? web.getRemoteAddress() : null;
    }

    /** Filtro que recusa a tentativa de login de um IP bloqueado antes de conferir a senha. */
    public OncePerRequestFilter filtro() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain cadeia)
                    throws ServletException, IOException {
                boolean tentativaDeLogin = "POST".equals(req.getMethod()) && "/entrar".equals(req.getServletPath());
                if (tentativaDeLogin && bloqueado(req.getRemoteAddr())) {
                    resp.sendRedirect(req.getContextPath() + "/entrar?bloqueado");
                    return;
                }
                cadeia.doFilter(req, resp);
            }
        };
    }

    private static final class Registro {
        int erros;
        Instant bloqueadoAte;
        final Instant inicio = Instant.now();

        /** Erros esparsos (mais de 1 hora atrás) não contam. */
        boolean expirado(Instant agora) {
            boolean bloqueioVencido = bloqueadoAte != null && agora.isAfter(bloqueadoAte);
            return bloqueioVencido || inicio.plus(Duration.ofHours(1)).isBefore(agora);
        }
    }
}
