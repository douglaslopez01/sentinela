package br.com.vagasmonitor.core.modelo;

/** Os dois "painéis" que o sistema monitora. */
public enum Categoria {

    /** Vagas presenciais em Corumbá-MS e nas empresas acompanhadas (mineradoras etc.). */
    CORUMBA("Corumbá-MS"),

    /** Vagas home office para desenvolvedor júnior ou estagiário. */
    DEV_REMOTO("Dev Júnior / Estágio (home office)"),

    /** Vagas postadas (em texto ou print) nos grupos de WhatsApp escolhidos. */
    WHATSAPP("Grupos do WhatsApp");

    private final String descricao;

    Categoria(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
