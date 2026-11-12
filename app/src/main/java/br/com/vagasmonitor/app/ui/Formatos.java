package br.com.vagasmonitor.app.ui;

import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import br.com.vagasmonitor.app.R;

/** Formatação de datas para exibição. */
final class Formatos {

    private Formatos() { }

    /** "hoje", "ontem", "há 3 dias" ou "05/11/2026". 0 = data desconhecida → "". */
    static String dataRelativa(Context ctx, long millis) {
        if (millis <= 0) {
            return "";
        }
        long dias = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - millis);
        if (dias <= 0) {
            return ctx.getString(R.string.data_hoje);
        }
        if (dias == 1) {
            return ctx.getString(R.string.data_ontem);
        }
        if (dias < 30) {
            return ctx.getResources().getQuantityString(R.plurals.data_ha_dias, (int) dias, (int) dias);
        }
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(millis));
    }

    /** "11/11 às 14:30". */
    static String dataHora(long millis) {
        return new SimpleDateFormat("dd/MM 'às' HH:mm", Locale.getDefault()).format(new Date(millis));
    }
}
