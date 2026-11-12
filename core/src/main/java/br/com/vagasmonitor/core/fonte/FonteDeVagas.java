package br.com.vagasmonitor.core.fonte;

import java.io.IOException;
import java.util.List;

import br.com.vagasmonitor.core.modelo.Vaga;

/**
 * Um lugar onde vagas são publicadas (Gupy, LinkedIn, página de carreiras...).
 * <p>
 * Para adicionar um site novo ao sistema basta criar uma classe que
 * implemente esta interface e registrá-la em
 * {@link br.com.vagasmonitor.core.config.ConfiguracaoPadrao}.
 */
public interface FonteDeVagas {

    /** Nome curto exibido ao usuário, ex.: "LinkedIn" ou "Gupy · LHG Mining". */
    String nome();

    /** Busca as vagas publicadas agora. */
    List<Vaga> buscar() throws IOException;
}
