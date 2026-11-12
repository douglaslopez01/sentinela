package br.com.vagasmonitor.app.whatsapp;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import br.com.vagasmonitor.app.R;
import br.com.vagasmonitor.app.ui.Aba;
import br.com.vagasmonitor.app.ui.MainActivity;

/**
 * Tela invisível que aparece no menu "Compartilhar" do Android.
 * Recebe prints (um ou vários) ou textos, lê e salva na aba WhatsApp.
 */
public class ImportarPrintActivity extends Activity {

    private final ExecutorService trabalho = Executors.newSingleThreadExecutor();
    private final Handler telaPrincipal = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent pedido = getIntent();
        List<Uri> imagens = imagens(pedido);
        String texto = pedido.getStringExtra(Intent.EXTRA_TEXT);

        if (imagens.isEmpty() && (texto == null || texto.trim().isEmpty())) {
            terminar(getString(R.string.importar_nada));
            return;
        }
        Toast.makeText(this, R.string.importar_lendo, Toast.LENGTH_SHORT).show();
        trabalho.execute(() -> {
            int salvas = 0;
            int falhas = 0;
            for (Uri imagem : imagens) {
                try {
                    if (RegistradorVagasWhatsApp.processarPrint(this, imagem,
                            RegistradorVagasWhatsApp.ORIGEM_COMPARTILHADO, "", texto,
                            System.currentTimeMillis(), true) != null) {
                        salvas++;
                    }
                } catch (IOException | SecurityException e) {
                    falhas++;
                }
            }
            if (imagens.isEmpty() && RegistradorVagasWhatsApp.salvarTextoCompartilhado(this, texto.trim())) {
                salvas++;
            }
            String mensagem = falhas > 0
                    ? getString(R.string.importar_falhou, falhas)
                    : salvas > 0
                    ? getResources().getQuantityString(R.plurals.importar_salvas, salvas, salvas)
                    : getString(R.string.importar_ja_existia);
            int total = salvas;
            telaPrincipal.post(() -> {
                if (total > 0) {
                    startActivity(MainActivity.abrirNaAba(this, Aba.WHATSAPP));
                }
                terminar(mensagem);
            });
        });
    }

    private void terminar(String mensagem) {
        Toast.makeText(this, mensagem, Toast.LENGTH_LONG).show();
        finish();
    }

    @SuppressWarnings("deprecation")
    private static List<Uri> imagens(Intent pedido) {
        List<Uri> uris = new ArrayList<>();
        String tipo = pedido.getType();
        if (tipo == null || !tipo.startsWith("image/")) {
            return uris;
        }
        if (Intent.ACTION_SEND.equals(pedido.getAction())) {
            Uri uri = Build.VERSION.SDK_INT >= 33
                    ? pedido.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class)
                    : pedido.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null) {
                uris.add(uri);
            }
        } else if (Intent.ACTION_SEND_MULTIPLE.equals(pedido.getAction())) {
            ArrayList<Uri> varias = Build.VERSION.SDK_INT >= 33
                    ? pedido.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri.class)
                    : pedido.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (varias != null) {
                uris.addAll(varias);
            }
        }
        return uris;
    }

    @Override
    protected void onDestroy() {
        trabalho.shutdown();
        super.onDestroy();
    }
}
