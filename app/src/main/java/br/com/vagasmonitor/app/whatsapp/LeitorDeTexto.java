package br.com.vagasmonitor.app.whatsapp;

import android.content.Context;
import android.net.Uri;

import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

/**
 * Lê o texto de uma imagem (OCR) com o ML Kit do Google.
 * Roda 100% no celular, sem internet. Chame fora da thread principal.
 */
final class LeitorDeTexto {

    private static final long TEMPO_MAXIMO_SEGUNDOS = 30;

    private LeitorDeTexto() { }

    static String ler(Context context, Uri imagem) throws IOException {
        TextRecognizer leitor = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        try {
            InputImage entrada = InputImage.fromFilePath(context, imagem);
            Text resultado = Tasks.await(leitor.process(entrada), TEMPO_MAXIMO_SEGUNDOS, TimeUnit.SECONDS);
            return resultado.getText().trim();
        } catch (ExecutionException | TimeoutException e) {
            throw new IOException("Não foi possível ler o texto do print", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Leitura do print interrompida", e);
        } finally {
            leitor.close();
        }
    }
}
