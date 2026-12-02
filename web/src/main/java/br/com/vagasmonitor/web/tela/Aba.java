package br.com.vagasmonitor.web.tela;

import java.util.Arrays;
import java.util.Optional;

import br.com.vagasmonitor.core.modelo.Categoria;

/** Abas de vagas do site. O "caminho" aparece no endereço: /vagas/corumba, /vagas/dev... */
public enum Aba {

    CORUMBA("corumba", "Corumbá-MS", Categoria.CORUMBA,
            "Nenhuma vaga ainda. Clique em Atualizar para buscar agora."),
    DEV("dev", "Dev Remoto", Categoria.DEV_REMOTO,
            "Nenhuma vaga ainda. Clique em Atualizar para buscar agora."),
    WHATSAPP("whatsapp", "WhatsApp", Categoria.WHATSAPP,
            "Nenhuma vaga dos grupos ainda. Envie um print ou cole o texto de uma vaga acima."),
    FAVORITAS("favoritas", "Favoritas", null,
            "Clique na estrela de uma vaga para guardá-la aqui."),
    CANDIDATURAS("candidaturas", "Candidaturas", null,
            "Quando se candidatar a uma vaga, clique em \"Já me candidatei\" no cartão dela: "
                    + "ela sai da busca e fica guardada aqui.");

    private final String caminho;
    private final String titulo;
    private final Categoria categoria;
    private final String mensagemVazia;

    Aba(String caminho, String titulo, Categoria categoria, String mensagemVazia) {
        this.caminho = caminho;
        this.titulo = titulo;
        this.categoria = categoria;
        this.mensagemVazia = mensagemVazia;
    }

    public static Optional<Aba> pelo(String caminho) {
        return Arrays.stream(values()).filter(a -> a.caminho.equals(caminho)).findFirst();
    }

    public String getCaminho() { return caminho; }
    public String getTitulo() { return titulo; }
    public Categoria getCategoria() { return categoria; }
    public String getMensagemVazia() { return mensagemVazia; }
}
