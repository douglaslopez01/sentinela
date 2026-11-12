package br.com.vagasmonitor.web.tela;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

/**
 * Datas no horário de Corumbá (MS). Usado nas páginas como {@code @fmt}.
 * Ex.: {@code ${@fmt.dataRelativa(v.data)}}
 */
@Component("fmt")
public class Formatos {

    private static final ZoneId FUSO = ZoneId.of("America/Campo_Grande");
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(FUSO);
    private static final DateTimeFormatter DIA_HORA = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm").withZone(FUSO);

    /** "hoje", "ontem", "há 3 dias" ou "05/11/2026". */
    public String dataRelativa(long millis) {
        if (millis <= 0) {
            return "";
        }
        long dias = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - millis);
        if (dias <= 0) {
            return "hoje";
        }
        if (dias == 1) {
            return "ontem";
        }
        return dias < 30 ? "há " + dias + " dias" : DIA.format(Instant.ofEpochMilli(millis));
    }

    /** "12/11 às 14:30" (null → ""). */
    public String dataHora(Instant instante) {
        return instante == null ? "" : DIA_HORA.format(instante);
    }
}
