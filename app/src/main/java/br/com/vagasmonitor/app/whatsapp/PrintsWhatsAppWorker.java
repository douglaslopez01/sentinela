package br.com.vagasmonitor.app.whatsapp;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import br.com.vagasmonitor.app.dados.Preferencias;

/**
 * Lê os prints que chegam nos grupos monitorados.
 * <p>
 * A notificação só diz "📷 Foto": a imagem em si é procurada na pasta
 * "WhatsApp Images" da galeria, entre as que chegaram logo depois da
 * mensagem. Por isso o download automático de fotos precisa estar ligado.
 */
public class PrintsWhatsAppWorker extends Worker {

    private static final String GRUPO = "grupo";
    private static final String REMETENTE = "remetente";
    private static final String LEGENDA = "legenda";
    private static final String HORARIO = "horario";
    private static final String IMAGEM = "imagem";

    /** Aceita imagens salvas até 2 min antes da notificação (relógios e downloads variam). */
    private static final long FOLGA_SEGUNDOS = 120;
    private static final int MAX_IMAGENS_POR_MENSAGEM = 3;
    private static final int MAX_TENTATIVAS = 4;

    public PrintsWhatsAppWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    static void agendar(Context context, MensagemDeGrupo m) {
        Data dados = new Data.Builder()
                .putString(GRUPO, m.grupo)
                .putString(REMETENTE, m.remetente)
                .putString(LEGENDA, m.texto)
                .putLong(HORARIO, m.horario > 0 ? m.horario : System.currentTimeMillis())
                .putString(IMAGEM, m.imagem == null ? null : m.imagem.toString())
                .build();
        OneTimeWorkRequest pedido = new OneTimeWorkRequest.Builder(PrintsWhatsAppWorker.class)
                .setInputData(dados)
                .setInitialDelay(8, TimeUnit.SECONDS) // tempo para o WhatsApp baixar a foto
                .setBackoffCriteria(BackoffPolicy.LINEAR, 20, TimeUnit.SECONDS)
                .build();
        // A mesma mensagem pode gerar várias notificações: processa só uma vez.
        String nome = "print_" + m.grupo + "_" + m.horario + "_" + m.remetente;
        WorkManager.getInstance(context).enqueueUniqueWork(nome, ExistingWorkPolicy.KEEP, pedido);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        Data d = getInputData();
        long horario = d.getLong(HORARIO, System.currentTimeMillis());

        List<Uri> candidatas = new ArrayList<>();
        String imagemInformada = d.getString(IMAGEM);
        if (imagemInformada != null) {
            candidatas.add(Uri.parse(imagemInformada));
        }
        candidatas.addAll(imagensRecentesDoWhatsApp(ctx, horario));

        Preferencias prefs = new Preferencias(ctx);
        boolean leuAlguma = false;
        for (Uri uri : candidatas) {
            if (prefs.printJaProcessado(uri.toString())) {
                continue;
            }
            try {
                RegistradorVagasWhatsApp.processarPrint(ctx, uri, d.getString(GRUPO), d.getString(REMETENTE),
                        d.getString(LEGENDA), horario, false);
                prefs.marcarPrintProcessado(uri.toString());
                leuAlguma = true;
            } catch (IOException | SecurityException semAcesso) {
                // Imagem indisponível (sem permissão ou ainda baixando): tenta a próxima.
            }
        }
        if (!leuAlguma && getRunAttemptCount() < MAX_TENTATIVAS) {
            return Result.retry(); // a foto ainda não terminou de baixar
        }
        return Result.success();
    }

    /** Imagens da pasta "WhatsApp Images" (sem a subpasta "Sent") salvas perto do horário da mensagem. */
    private static List<Uri> imagensRecentesDoWhatsApp(Context ctx, long horarioMensagem) {
        List<Uri> uris = new ArrayList<>();
        Uri colecao = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String coluna = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ? MediaStore.MediaColumns.RELATIVE_PATH
                : MediaStore.MediaColumns.DATA;
        String selecao = coluna + " LIKE ? AND " + coluna + " NOT LIKE ? AND "
                + MediaStore.MediaColumns.DATE_ADDED + " >= ?";
        String[] args = {"%WhatsApp%Images%", "%/Sent%",
                String.valueOf(horarioMensagem / 1000 - FOLGA_SEGUNDOS)};
        String[] colunas = {MediaStore.MediaColumns._ID};
        try (Cursor c = ctx.getContentResolver().query(colecao, colunas, selecao, args,
                MediaStore.MediaColumns.DATE_ADDED + " DESC")) {
            while (c != null && c.moveToNext() && uris.size() < MAX_IMAGENS_POR_MENSAGEM) {
                uris.add(ContentUris.withAppendedId(colecao, c.getLong(0)));
            }
        } catch (SecurityException semPermissao) {
            // Usuário não liberou o acesso às fotos: só o modo "compartilhar" funciona.
        }
        return uris;
    }
}
