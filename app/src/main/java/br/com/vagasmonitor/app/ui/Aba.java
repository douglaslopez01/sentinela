package br.com.vagasmonitor.app.ui;

import androidx.annotation.StringRes;

import br.com.vagasmonitor.app.R;
import br.com.vagasmonitor.core.modelo.Categoria;

/** As abas da tela principal, na ordem em que aparecem. */
public enum Aba {

    CORUMBA(R.string.aba_corumba, Categoria.CORUMBA),
    DEV_REMOTO(R.string.aba_dev, Categoria.DEV_REMOTO),
    WHATSAPP(R.string.aba_whatsapp, Categoria.WHATSAPP),
    FAVORITAS(R.string.aba_favoritas, null),
    MAIS_SITES(R.string.aba_sites, null);

    @StringRes
    private final int titulo;
    /** Categoria de vagas exibida na aba (null nas abas especiais). */
    private final Categoria categoria;

    Aba(@StringRes int titulo, Categoria categoria) {
        this.titulo = titulo;
        this.categoria = categoria;
    }

    @StringRes
    public int getTitulo() {
        return titulo;
    }

    public Categoria getCategoria() {
        return categoria;
    }
}
