package br.com.vagasmonitor.web.dados;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import br.com.vagasmonitor.core.filtro.DetectorDeVaga;
import br.com.vagasmonitor.core.filtro.Filtros;
import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Modalidade;
import br.com.vagasmonitor.core.modelo.Vaga;

/** Uma vaga salva no banco do servidor (mesmos campos do app Android). */
@Entity
@Table(name = "vagas", indexes = @Index(name = "idx_categoria", columnList = "categoria"))
public class VagaRegistro {

    @Id
    @Column(length = 200)
    private String id;

    @Column(length = 500)
    private String titulo;
    @Column(length = 300)
    private String empresa;
    @Column(length = 200)
    private String local;
    @Column(length = 20)
    private String modalidade;
    @Column(length = 20)
    private String categoria;
    @Column(length = 100)
    private String fonte;
    @Column(length = 1000)
    private String url;

    private long publicadaEm;
    private long encontradaEm;
    private long vistaNaFonteEm;
    private boolean nova;
    private boolean favorita;

    /**
     * O usuário já se candidatou: a vaga sai das abas de busca e fica na aba "Candidaturas".
     * O DEFAULT faz o banco antigo ganhar a coluna sem erro (vagas existentes = não candidatadas).
     */
    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private boolean candidatada;
    /** Quando marcou a candidatura (para ordenar e mostrar "há 3 dias"). */
    @Column(nullable = false, columnDefinition = "BIGINT DEFAULT 0")
    private long candidatadaEm;

    /** Só WhatsApp: mensagem completa ou texto lido do print. */
    @Lob
    private String texto;
    /** Só WhatsApp: nome do arquivo do print na pasta de prints. */
    @Column(length = 100)
    private String imagem;

    protected VagaRegistro() { } // usado pelo banco

    public static VagaRegistro de(Vaga v, long agora) {
        VagaRegistro r = new VagaRegistro();
        r.id = v.getId();
        r.titulo = v.getTitulo();
        r.empresa = v.getEmpresa();
        r.local = v.getLocal();
        r.modalidade = v.getModalidade().name();
        r.categoria = v.getCategoria().name();
        r.fonte = v.getFonte();
        r.url = v.getUrl();
        r.publicadaEm = v.getPublicadaEm();
        r.encontradaEm = agora;
        r.vistaNaFonteEm = agora;
        r.nova = true;
        return r;
    }

    public static VagaRegistro doWhatsApp(String id, String origem, String texto, String imagem, long agora) {
        VagaRegistro r = new VagaRegistro();
        r.id = id;
        r.titulo = DetectorDeVaga.titulo(texto);
        r.empresa = origem;
        r.local = DetectorDeVaga.citaCorumba(texto) ? "Corumbá - MS" : "";
        r.modalidade = Modalidade.deTexto(texto).name();
        r.categoria = Categoria.WHATSAPP.name();
        r.fonte = imagem == null ? "WhatsApp" : "WhatsApp · print";
        r.url = "";
        r.publicadaEm = agora;
        r.encontradaEm = agora;
        r.vistaNaFonteEm = agora;
        r.nova = true;
        r.texto = texto;
        r.imagem = imagem;
        return r;
    }

    public boolean isWhatsApp() {
        return Categoria.WHATSAPP.name().equals(categoria);
    }

    /** "Corumbá - MS · Presencial" para exibir no cartão. */
    public String getLocalEModalidade() {
        String tipo = isWhatsApp()
                ? (imagem != null ? "Print" : "Mensagem")
                : Modalidade.valueOf(modalidade).getDescricao();
        return local == null || local.isBlank() ? tipo : local + " · " + tipo;
    }

    /** Data usada para ordenar e exibir: publicação, ou quando foi encontrada. */
    public long getData() {
        return publicadaEm > 0 ? publicadaEm : encontradaEm;
    }

    // ----- apoio para a tela -----

    /** "presencial", "remoto", "hibrido" ou "outro": usado no filtro e na cor da etiqueta. */
    public String getModalidadeChave() {
        if (isWhatsApp()) {
            return "outro";
        }
        return switch (Modalidade.valueOf(modalidade)) {
            case PRESENCIAL -> "presencial";
            case REMOTO -> "remoto";
            case HIBRIDO -> "hibrido";
            case NAO_INFORMADO -> "outro";
        };
    }

    /** Texto da etiqueta de modalidade ("Home office", "Presencial", "Print"...). */
    public String getModalidadeTexto() {
        if (isWhatsApp()) {
            return imagem != null ? "Print" : "Mensagem";
        }
        return Modalidade.valueOf(modalidade).getDescricao();
    }

    /** Iniciais da empresa para o "avatar" do cartão: "LHG Mining" → "LM". */
    public String getIniciais() {
        String[] palavras = (empresa == null ? "" : empresa).replaceAll("[^\\p{L}\\p{N} ]", " ").trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : palavras) {
            if (!p.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(p.charAt(0)));
            }
        }
        return sb.length() == 0 ? "?" : sb.toString();
    }

    /** Cor fixa por empresa (0 a 7): a mesma empresa sempre tem a mesma cor. */
    public int getCorAvatar() {
        return Math.floorMod(empresa == null ? 0 : empresa.hashCode(), 8);
    }

    /** Identificador do cartão na página (para voltar a ele depois de favoritar). */
    public String getAncora() {
        return "vaga-" + Integer.toHexString(id.hashCode());
    }

    /** Vaga de Java (ou Spring, Quarkus...)? Usado para destacar e ordenar o painel Dev. */
    public boolean isJava() {
        return Filtros.citaJava(titulo);
    }

    /** "estagio", "junior" ou "" — para a etiqueta e o filtro de nível. */
    public String getNivel() {
        return isWhatsApp() ? "" : Filtros.nivel(titulo);
    }

    /** Texto usado pela busca instantânea: título, empresa, local e fonte. */
    public String getTextoBusca() {
        return String.join(" ", titulo, empresa, local == null ? "" : local, fonte);
    }

    public String getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getEmpresa() { return empresa; }
    public String getLocal() { return local; }
    public String getCategoria() { return categoria; }
    public String getFonte() { return fonte; }
    public String getUrl() { return url; }

    /** Só devolve o link se for http(s): impede links perigosos (ex.: "javascript:") na página. */
    public String getUrlSegura() {
        return url != null && (url.startsWith("https://") || url.startsWith("http://")) ? url : null;
    }
    public long getEncontradaEm() { return encontradaEm; }
    public long getPublicadaEm() { return publicadaEm; }
    public boolean isNova() { return nova; }
    public boolean isFavorita() { return favorita; }
    public String getTexto() { return texto; }
    public String getImagem() { return imagem; }

    public boolean isCandidatada() { return candidatada; }
    public long getCandidatadaEm() { return candidatadaEm; }

    void setFavorita(boolean favorita) { this.favorita = favorita; }
    void setCandidatada(boolean candidatada, long quando) {
        this.candidatada = candidatada;
        this.candidatadaEm = candidatada ? quando : 0;
    }
    void setNova(boolean nova) { this.nova = nova; }
    void setVistaNaFonteEm(long quando) { this.vistaNaFonteEm = quando; }
}
