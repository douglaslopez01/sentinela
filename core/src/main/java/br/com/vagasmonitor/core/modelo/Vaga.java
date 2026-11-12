package br.com.vagasmonitor.core.modelo;

import java.util.Objects;

import br.com.vagasmonitor.core.util.Textos;

/**
 * Uma vaga de emprego encontrada em alguma fonte.
 * <p>
 * Objeto imutável: crie com {@link #builder()}.
 */
public final class Vaga {

    private final String id;
    private final String titulo;
    private final String empresa;
    private final String local;
    private final Modalidade modalidade;
    private final Categoria categoria;
    private final String fonte;
    private final String url;
    /** Data de publicação em milissegundos (epoch). 0 = desconhecida. */
    private final long publicadaEm;

    private Vaga(Builder b) {
        this.fonte = exigir(b.fonte, "fonte");
        this.id = b.fonte + ":" + exigir(b.idExterno, "idExterno");
        this.titulo = exigir(b.titulo, "titulo").trim();
        this.empresa = Textos.vazio(b.empresa) ? "Empresa não informada" : b.empresa.trim();
        this.local = b.local == null ? "" : b.local.trim();
        this.modalidade = b.modalidade == null ? Modalidade.NAO_INFORMADO : b.modalidade;
        this.categoria = Objects.requireNonNull(b.categoria, "categoria");
        this.url = exigir(b.url, "url");
        this.publicadaEm = b.publicadaEm;
    }

    private static String exigir(String valor, String campo) {
        if (Textos.vazio(valor)) {
            throw new IllegalArgumentException("Campo obrigatório vazio: " + campo);
        }
        return valor;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Identificador único: "fonte:idNaFonte". */
    public String getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getEmpresa() { return empresa; }
    public String getLocal() { return local; }
    public Modalidade getModalidade() { return modalidade; }
    public Categoria getCategoria() { return categoria; }
    public String getFonte() { return fonte; }
    public String getUrl() { return url; }
    public long getPublicadaEm() { return publicadaEm; }

    /**
     * Chave usada para detectar a mesma vaga publicada em fontes diferentes
     * (ex.: a mesma vaga na Gupy e no LinkedIn).
     */
    public String chaveDuplicidade() {
        return Textos.normalizar(titulo) + "|" + Textos.normalizar(empresa);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Vaga && ((Vaga) o).id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return titulo + " — " + empresa + " (" + local + ", " + modalidade.getDescricao() + ") [" + fonte + "]";
    }

    /** Construtor passo a passo de {@link Vaga}. */
    public static final class Builder {
        private String idExterno;
        private String titulo;
        private String empresa;
        private String local;
        private Modalidade modalidade;
        private Categoria categoria;
        private String fonte;
        private String url;
        private long publicadaEm;

        private Builder() { }

        public Builder idExterno(String v) { this.idExterno = v; return this; }
        public Builder titulo(String v) { this.titulo = v; return this; }
        public Builder empresa(String v) { this.empresa = v; return this; }
        public Builder local(String v) { this.local = v; return this; }
        public Builder modalidade(Modalidade v) { this.modalidade = v; return this; }
        public Builder categoria(Categoria v) { this.categoria = v; return this; }
        public Builder fonte(String v) { this.fonte = v; return this; }
        public Builder url(String v) { this.url = v; return this; }
        public Builder publicadaEm(long v) { this.publicadaEm = v; return this; }

        public Vaga build() {
            return new Vaga(this);
        }
    }
}
