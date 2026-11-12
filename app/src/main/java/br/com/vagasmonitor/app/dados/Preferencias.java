package br.com.vagasmonitor.app.dados;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Configurações do usuário e informações da última busca. */
public class Preferencias {

    public static final int[] INTERVALOS_HORAS = {1, 3, 6, 12, 24};

    private static final String ARQUIVO = "vagas_monitor";
    private static final String INTERVALO = "intervalo_horas";
    private static final String NOTIFICACOES = "notificacoes";
    private static final String ULTIMA_BUSCA = "ultima_busca";
    private static final String ULTIMOS_ERROS = "ultimos_erros";
    private static final String GRUPOS_WHATSAPP = "grupos_whatsapp";
    private static final String PRINTS_PROCESSADOS = "prints_processados";
    private static final int MAX_PRINTS_LEMBRADOS = 300;

    private final SharedPreferences prefs;

    public Preferencias(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }

    public int getIntervaloHoras() {
        return prefs.getInt(INTERVALO, 3);
    }

    public void setIntervaloHoras(int horas) {
        prefs.edit().putInt(INTERVALO, horas).apply();
    }

    public boolean isNotificacoesAtivas() {
        return prefs.getBoolean(NOTIFICACOES, true);
    }

    public void setNotificacoesAtivas(boolean ativas) {
        prefs.edit().putBoolean(NOTIFICACOES, ativas).apply();
    }

    /** 0 = o app ainda nunca buscou vagas. */
    public long getUltimaBusca() {
        return prefs.getLong(ULTIMA_BUSCA, 0);
    }

    /** Texto com as fontes que falharam na última busca ("" = nenhuma). */
    public String getUltimosErros() {
        return prefs.getString(ULTIMOS_ERROS, "");
    }

    // ----- WhatsApp -----

    /** Nomes dos grupos como o usuário digitou, separados por vírgula. */
    public String getGruposWhatsAppTexto() {
        return prefs.getString(GRUPOS_WHATSAPP, "");
    }

    public List<String> getGruposWhatsApp() {
        List<String> grupos = new ArrayList<>();
        for (String g : getGruposWhatsAppTexto().split(",")) {
            if (!g.trim().isEmpty()) {
                grupos.add(g.trim());
            }
        }
        return grupos;
    }

    public void setGruposWhatsApp(String texto) {
        prefs.edit().putString(GRUPOS_WHATSAPP, texto == null ? "" : texto.trim()).apply();
    }

    /** Evita ler o mesmo print duas vezes. */
    public boolean printJaProcessado(String uri) {
        return prefs.getStringSet(PRINTS_PROCESSADOS, Collections.emptySet()).contains(uri);
    }

    public synchronized void marcarPrintProcessado(String uri) {
        Set<String> lidos = new HashSet<>(prefs.getStringSet(PRINTS_PROCESSADOS, Collections.emptySet()));
        if (lidos.size() > MAX_PRINTS_LEMBRADOS) {
            lidos.clear(); // só importa lembrar os recentes
        }
        lidos.add(uri);
        prefs.edit().putStringSet(PRINTS_PROCESSADOS, lidos).apply();
    }

    public void registrarBusca(long quando, Map<String, String> erros) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : erros.entrySet()) {
            sb.append("• ").append(e.getKey()).append(": ").append(e.getValue()).append('\n');
        }
        prefs.edit()
                .putLong(ULTIMA_BUSCA, quando)
                .putString(ULTIMOS_ERROS, sb.toString().trim())
                .apply();
    }
}
