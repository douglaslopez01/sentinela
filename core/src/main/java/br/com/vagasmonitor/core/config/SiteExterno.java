package br.com.vagasmonitor.core.config;

import br.com.vagasmonitor.core.modelo.Categoria;

/**
 * Site que o aplicativo não lê sozinho (porque bloqueia acesso automático,
 * como Glassdoor e Indeed), mas que pode ser aberto no navegador com a
 * busca já preenchida.
 */
public final class SiteExterno {

    private final String nome;
    private final String descricao;
    private final String url;
    private final Categoria categoria;

    public SiteExterno(String nome, String descricao, String url, Categoria categoria) {
        this.nome = nome;
        this.descricao = descricao;
        this.url = url;
        this.categoria = categoria;
    }

    public String getNome() { return nome; }
    public String getDescricao() { return descricao; }
    public String getUrl() { return url; }
    public Categoria getCategoria() { return categoria; }
}
