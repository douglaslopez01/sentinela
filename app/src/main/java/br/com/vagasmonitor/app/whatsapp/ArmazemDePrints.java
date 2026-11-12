package br.com.vagasmonitor.app.whatsapp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

/**
 * Guarda uma cópia dos prints dentro do app, para a vaga continuar com a
 * imagem mesmo se ela for apagada da galeria ou do WhatsApp.
 */
public final class ArmazemDePrints {

    private static final String PASTA = "prints";

    private ArmazemDePrints() { }

    /** Copia a imagem e devolve o caminho do arquivo salvo. */
    static String guardar(Context context, Uri origem) throws IOException {
        File pasta = new File(context.getFilesDir(), PASTA);
        if (!pasta.isDirectory() && !pasta.mkdirs()) {
            throw new IOException("Não foi possível criar a pasta de prints");
        }
        File destino = new File(pasta, UUID.randomUUID() + ".jpg");
        try (InputStream in = context.getContentResolver().openInputStream(origem);
             OutputStream out = new FileOutputStream(destino)) {
            if (in == null) {
                throw new IOException("Imagem não encontrada");
            }
            byte[] buffer = new byte[16 * 1024];
            int lidos;
            while ((lidos = in.read(buffer)) != -1) {
                out.write(buffer, 0, lidos);
            }
        }
        return destino.getAbsolutePath();
    }

    /** Abre o print reduzido para caber na tela sem gastar memória à toa. */
    public static Bitmap carregarReduzido(String caminho, int larguraMaxima) {
        BitmapFactory.Options medidas = new BitmapFactory.Options();
        medidas.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(caminho, medidas);
        int reducao = 1;
        while (medidas.outWidth / (reducao * 2) >= larguraMaxima) {
            reducao *= 2;
        }
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inSampleSize = reducao;
        return BitmapFactory.decodeFile(caminho, opcoes);
    }
}
