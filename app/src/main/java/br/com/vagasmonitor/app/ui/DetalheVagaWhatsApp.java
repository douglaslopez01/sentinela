package br.com.vagasmonitor.app.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import br.com.vagasmonitor.app.R;
import br.com.vagasmonitor.app.dados.VagaEntity;
import br.com.vagasmonitor.app.databinding.DialogVagaWhatsappBinding;
import br.com.vagasmonitor.app.whatsapp.ArmazemDePrints;
import br.com.vagasmonitor.app.whatsapp.PermissoesWhatsApp;

/** Janela com o print e o texto completo de uma vaga postada no WhatsApp. */
final class DetalheVagaWhatsApp {

    private DetalheVagaWhatsApp() { }

    static void mostrar(Context context, VagaEntity vaga) {
        DialogVagaWhatsappBinding b = DialogVagaWhatsappBinding.inflate(LayoutInflater.from(context));
        b.origem.setText(context.getString(R.string.whatsapp_origem, vaga.empresa,
                Formatos.dataRelativa(context, vaga.encontradaEm)));
        b.texto.setText(vaga.texto);

        if (vaga.imagem != null) {
            int largura = context.getResources().getDisplayMetrics().widthPixels;
            Bitmap print = ArmazemDePrints.carregarReduzido(vaga.imagem, largura);
            if (print != null) {
                b.print.setImageBitmap(print);
                b.print.setVisibility(View.VISIBLE);
            }
        }

        new MaterialAlertDialogBuilder(context)
                .setTitle(vaga.titulo)
                .setView(b.getRoot())
                .setPositiveButton(R.string.abrir_whatsapp, (d, w) -> abrirWhatsApp(context))
                .setNegativeButton(R.string.fechar, null)
                .show();
    }

    private static void abrirWhatsApp(Context context) {
        Intent whatsapp = PermissoesWhatsApp.abrirWhatsApp(context);
        if (whatsapp == null) {
            Toast.makeText(context, R.string.whatsapp_nao_instalado, Toast.LENGTH_LONG).show();
        } else {
            context.startActivity(whatsapp);
        }
    }
}
