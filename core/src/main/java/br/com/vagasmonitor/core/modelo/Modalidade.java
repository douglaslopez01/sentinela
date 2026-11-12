package br.com.vagasmonitor.core.modelo;

import br.com.vagasmonitor.core.util.Textos;

/** Forma de trabalho da vaga. */
public enum Modalidade {

    PRESENCIAL("Presencial"),
    HIBRIDO("Híbrido"),
    REMOTO("Home office"),
    NAO_INFORMADO("Não informado");

    private final String descricao;

    Modalidade(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    /**
     * Converte os textos usados pelos sites ("remote", "hybrid", "on-site",
     * "presencial", "home office"...) para a modalidade correspondente.
     */
    public static Modalidade deTexto(String texto) {
        String t = Textos.normalizar(texto);
        if (t.isEmpty()) {
            return NAO_INFORMADO;
        }
        if (t.contains("hibrid") || t.contains("hybrid")) {
            return HIBRIDO;
        }
        if (t.contains("remot") || t.contains("home office") || t.contains("homeoffice")
                || t.contains("anywhere") || t.contains("teletrabalho")) {
            return REMOTO;
        }
        if (t.contains("presencial") || t.contains("on-site") || t.contains("onsite")
                || t.contains("on site")) {
            return PRESENCIAL;
        }
        return NAO_INFORMADO;
    }
}
