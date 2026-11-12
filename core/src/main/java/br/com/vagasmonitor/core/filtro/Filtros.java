package br.com.vagasmonitor.core.filtro;

import java.util.regex.Pattern;

import br.com.vagasmonitor.core.modelo.Modalidade;
import br.com.vagasmonitor.core.util.Textos;

/**
 * Filtros prontos usados pelo sistema.
 * <p>
 * Os títulos são comparados já normalizados (minúsculos e sem acento),
 * então "Estágio", "ESTAGIO" e "estagio" são iguais.
 */
public final class Filtros {

    private Filtros() { }

    /**
     * Palavras que indicam vaga de entrada: júnior, estágio, trainee...
     * O "i" isolado cobre títulos como "Desenvolvedor Full Stack I" (nível 1).
     */
    private static final Pattern NIVEL_INICIAL = Pattern.compile(
            "\\b(jr|junior|estagi\\w*|trainee|aprendiz|intern|internship|entry[- ]level|"
                    + "iniciante|primeiro emprego|graduate|recem[- ]formad\\w*|i)\\b");

    /** Palavras que indicam vaga experiente (descartadas mesmo se o título citar "júnior"). */
    private static final Pattern NIVEL_EXPERIENTE = Pattern.compile(
            "\\b(pleno|pl|senior|sr|especialista|lider|lead|tech lead|staff|principal|experienced|experiente|"
                    + "coordenador\\w*|gerente|head|arquitet\\w*|manager)\\b|\\b(ii|iii|iv)\\b");

    /** Palavras que indicam vaga de desenvolvimento / tecnologia. */
    private static final Pattern AREA_DEV = Pattern.compile(
            "\\b(desenvolv\\w*|developer|dev|devs|programador\\w*|programacao|software|"
                    + "front[- ]?end|back[- ]?end|full[- ]?stack|mobile|android|ios|flutter|react\\w*|"
                    + "angular|vue|node\\w*|java|javascript|typescript|python|php|golang|go|kotlin|swift|"
                    + "\\.net|dotnet|c#|ruby|rails|sql|dados|data|qa|testes?|quality|devops|cloud|"
                    + "sistemas|web|ti|tecnologia|informatica|rpa|engenharia de software)\\b");

    /** Aceita apenas títulos de nível inicial (júnior, estágio, trainee) e não experientes. */
    public static FiltroVaga nivelInicial() {
        return vaga -> {
            String t = Textos.normalizar(vaga.getTitulo());
            return NIVEL_INICIAL.matcher(t).find() && !NIVEL_EXPERIENTE.matcher(t).find();
        };
    }

    /** Rejeita apenas títulos claramente experientes (útil quando o site já filtra por nível). */
    public static FiltroVaga semNivelExperiente() {
        return vaga -> !NIVEL_EXPERIENTE.matcher(Textos.normalizar(vaga.getTitulo())).find();
    }

    /** Aceita apenas vagas da área de desenvolvimento / tecnologia. */
    public static FiltroVaga areaDev() {
        return vaga -> AREA_DEV.matcher(Textos.normalizar(vaga.getTitulo())).find();
    }

    /** Aceita apenas vagas 100% remotas (home office). */
    public static FiltroVaga homeOffice() {
        return vaga -> vaga.getModalidade() == Modalidade.REMOTO;
    }

    /** Dev júnior/estágio em home office — a regra do painel "Dev Remoto". */
    public static FiltroVaga devJuniorHomeOffice() {
        return areaDev().e(nivelInicial()).e(homeOffice());
    }

    /**
     * Para sites internacionais: aceita só vagas abertas a quem mora no Brasil
     * ("Worldwide", "Brazil", "LATAM", "Americas"...).
     */
    public static FiltroVaga disponivelNoBrasil() {
        return vaga -> {
            String local = Textos.normalizar(vaga.getLocal());
            return local.isEmpty() || local.matches(
                    ".*\\b(worldwide|anywhere|global|brazil|brasil|latam|latin america|americas|south america)\\b.*");
        };
    }

    /**
     * Aceita vagas em Corumbá-MS (ou na vizinha Ladário-MS).
     * Descarta "Corumbá de Goiás", que aparece nas buscas por "Corumbá".
     */
    public static FiltroVaga emCorumba() {
        return vaga -> {
            String local = Textos.normalizar(vaga.getLocal() + " " + vaga.getTitulo());
            boolean citaCidade = local.contains("corumba") || local.contains("ladario");
            boolean ehGoias = local.contains("corumba de goias") || local.contains("cocalzinho");
            return citaCidade && !ehGoias;
        };
    }
}
