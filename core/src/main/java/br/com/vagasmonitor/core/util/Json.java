package br.com.vagasmonitor.core.util;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Leitura de JSON sem estourar NullPointerException quando um campo não existe. */
public final class Json {

    private static final Pattern NEXT_DATA = Pattern.compile(
            "<script id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>", Pattern.DOTALL);

    private Json() { }

    public static JsonElement ler(String json) throws IOException {
        try {
            return JsonParser.parseString(json);
        } catch (RuntimeException e) {
            throw new IOException("Resposta não é um JSON válido", e);
        }
    }

    /**
     * Sites feitos em Next.js (Gupy, Sólides) colocam os dados da página num
     * bloco {@code <script id="__NEXT_DATA__">}. Este método devolve o
     * objeto {@code props.pageProps} desse bloco.
     */
    public static JsonObject pagePropsNextJs(String html) throws IOException {
        Matcher m = NEXT_DATA.matcher(html);
        if (!m.find()) {
            throw new IOException("Página não contém __NEXT_DATA__ (o site pode ter mudado)");
        }
        JsonObject props = objeto(ler(m.group(1)), "props", "pageProps");
        if (props == null) {
            throw new IOException("__NEXT_DATA__ sem props.pageProps");
        }
        return props;
    }

    /** Navega pelo caminho de campos e devolve o objeto, ou null. */
    public static JsonObject objeto(JsonElement raiz, String... caminho) {
        JsonElement e = navegar(raiz, caminho);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
    }

    /** Navega pelo caminho de campos e devolve a lista (vazia se não existir). */
    public static JsonArray lista(JsonElement raiz, String... caminho) {
        JsonElement e = navegar(raiz, caminho);
        return e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
    }

    /** Navega pelo caminho de campos e devolve o texto, ou "" se não existir. */
    public static String texto(JsonElement raiz, String... caminho) {
        JsonElement e = navegar(raiz, caminho);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : "";
    }

    public static boolean booleano(JsonElement raiz, String... caminho) {
        JsonElement e = navegar(raiz, caminho);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() && e.getAsBoolean();
    }

    public static int inteiro(JsonElement raiz, int padrao, String... caminho) {
        JsonElement e = navegar(raiz, caminho);
        try {
            return e != null && e.isJsonPrimitive() ? e.getAsInt() : padrao;
        } catch (NumberFormatException ex) {
            return padrao;
        }
    }

    private static JsonElement navegar(JsonElement raiz, String... caminho) {
        JsonElement atual = raiz;
        for (String campo : caminho) {
            if (atual == null || !atual.isJsonObject()) {
                return null;
            }
            atual = atual.getAsJsonObject().get(campo);
        }
        return atual == null || atual.isJsonNull() ? null : atual;
    }
}
