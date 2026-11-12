package br.com.vagasmonitor.core.util;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;

/** Funções utilitárias para tratar textos, URLs e datas vindas dos sites. */
public final class Textos {

    private Textos() { }

    /** Minúsculas, sem acentos e sem espaços duplicados: "Estágio  TI" → "estagio ti". */
    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    /**
     * "Impressão digital" curta de um texto, ignorando acentos, maiúsculas,
     * espaços e pontuação. Textos iguais (ex.: a mesma vaga repostada) geram
     * o mesmo valor.
     */
    public static String impressaoDigital(String texto) {
        try {
            byte[] hash = java.security.MessageDigest.getInstance("SHA-1").digest(
                    normalizar(texto).replaceAll("[^a-z0-9]", "").getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 10; i++) {
                hex.append(String.format("%02x", hash[i]));
            }
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // SHA-1 existe em todo Java/Android
        }
    }

    /** true se o texto for nulo, vazio ou só tiver espaços. */
    public static boolean vazio(String texto) {
        return texto == null || texto.trim().isEmpty();
    }

    /** Codifica um parâmetro de URL usando %20 para espaços. */
    public static String codificarUrl(String valor) {
        try {
            return URLEncoder.encode(valor, "UTF-8").replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e); // UTF-8 sempre existe
        }
    }

    /** Junta cidade e estado ignorando partes vazias: ("Corumbá", "MS") → "Corumbá - MS". */
    public static String juntarLocal(String cidade, String estado) {
        boolean temCidade = !vazio(cidade);
        boolean temEstado = !vazio(estado);
        if (temCidade && temEstado) {
            return cidade.trim() + " - " + estado.trim();
        }
        if (temCidade) {
            return cidade.trim();
        }
        return temEstado ? estado.trim() : "";
    }

    /**
     * Converte datas ISO-8601 ("2026-11-11", "2026-11-11T15:20:21.115Z",
     * "2026-11-11T15:20:21") para milissegundos. Retorna 0 se não conseguir.
     */
    public static long dataIsoParaMillis(String data) {
        if (vazio(data)) {
            return 0;
        }
        String d = data.trim();
        try {
            if (d.length() == 10) {
                return LocalDate.parse(d).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
            }
            if (d.endsWith("Z")) {
                return Instant.parse(d).toEpochMilli();
            }
            if (d.matches(".*[+-]\\d\\d:\\d\\d$")) {
                return OffsetDateTime.parse(d).toInstant().toEpochMilli();
            }
            return java.time.LocalDateTime.parse(d).toInstant(ZoneOffset.UTC).toEpochMilli();
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
