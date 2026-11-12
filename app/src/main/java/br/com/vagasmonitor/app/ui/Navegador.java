package br.com.vagasmonitor.app.ui;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import br.com.vagasmonitor.app.R;

/** Abre links no navegador do celular. */
final class Navegador {

    private Navegador() { }

    static void abrir(Context context, String url) {
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.erro_sem_navegador, Toast.LENGTH_LONG).show();
        }
    }
}
