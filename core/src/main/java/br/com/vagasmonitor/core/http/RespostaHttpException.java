package br.com.vagasmonitor.core.http;

import java.io.IOException;

/** O site respondeu, mas com um código de erro (ex.: 404, 429, 500). */
public class RespostaHttpException extends IOException {

    private final int codigo;

    public RespostaHttpException(int codigo, String site) {
        super("HTTP " + codigo + " ao acessar " + site);
        this.codigo = codigo;
    }

    public int getCodigo() {
        return codigo;
    }

    /** Erros 5xx costumam ser passageiros; 4xx (ex.: 404, 429) não adianta repetir na hora. */
    public boolean valeTentarDeNovo() {
        return codigo >= 500;
    }
}
