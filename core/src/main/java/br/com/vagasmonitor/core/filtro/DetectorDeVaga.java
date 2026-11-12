package br.com.vagasmonitor.core.filtro;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.com.vagasmonitor.core.util.Textos;

/**
 * Decide se um texto livre (mensagem de grupo ou texto lido de um print)
 * é um anúncio de vaga, e tenta extrair um título curto para ele.
 * <p>
 * Funciona por pontos: palavras fortes ("vaga", "contrata-se") valem 2,
 * palavras de apoio ("requisitos", "salário") valem 1, e contatos
 * (telefone, e-mail) valem 1. A partir de {@link #PONTOS_MINIMOS} é vaga.
 */
public final class DetectorDeVaga {

    static final int PONTOS_MINIMOS = 3;

    private static final Pattern PALAVRAS_FORTES = Pattern.compile(
            "\\b(vagas?|contrata(-se| se)?|contratamos|contratando|contratacao|processo seletivo|"
                    + "oportunidade de (emprego|trabalho)|precisa-se|precisamos de|selecionamos|"
                    + "trabalhe conosco|banco de talentos|estagio|jovem aprendiz)\\b");

    private static final Pattern PALAVRAS_APOIO = Pattern.compile(
            "\\b(requisitos?|salario|remuneracao|beneficios?|experiencia|cargo|funcao|"
                    + "carteira assinada|clt|horario|escala|interessados|vale[- ]transporte|"
                    + "vale[- ]alimentacao|escolaridade|ensino (medio|fundamental|superior)|"
                    + "candidat\\w*|curriculos?|cnh|atividades|disponibilidade)\\b");

    private static final Pattern CONTATO = Pattern.compile(
            "[\\w.+-]+@[\\w-]+\\.[\\w.]+|\\(?\\d{2}\\)?\\s?9?\\d{4}[- ]?\\d{4}|wa\\.me/|chamar no (zap|whats)");

    /** "Vaga para Vendedor", "Cargo: Auxiliar", "Contrata-se Pedreiro"... */
    private static final Pattern CARGO = Pattern.compile(
            "(?i)(?:vagas?\\s*(?:de|para|p/)?|cargo|fun[cç][aã]o|contrata-se|contrata se|contratamos|"
                    + "precisa-se de|precisamos de|oportunidade para)\\s*[:\\-–]?\\s*([^\\n.!?;:|]{3,60})");

    private DetectorDeVaga() { }

    public static boolean pareceVaga(String texto) {
        return pontuacao(texto) >= PONTOS_MINIMOS;
    }

    static int pontuacao(String texto) {
        String t = Textos.normalizar(texto);
        if (t.isEmpty()) {
            return 0;
        }
        int pontos = 2 * contar(PALAVRAS_FORTES, t) + contar(PALAVRAS_APOIO, t);
        if (CONTATO.matcher(t).find()) {
            pontos++;
        }
        // Pergunta curta ("alguém sabe de vaga?") não é anúncio.
        if (t.length() < 80 && t.trim().endsWith("?")) {
            pontos -= 3;
        }
        return pontos;
    }

    /** Conta quantas palavras DIFERENTES do grupo aparecem (repetir "vaga" 5x não ajuda). */
    private static int contar(Pattern padrao, String texto) {
        java.util.Set<String> achadas = new java.util.HashSet<>();
        Matcher m = padrao.matcher(texto);
        while (m.find()) {
            achadas.add(m.group(1));
        }
        return Math.min(achadas.size(), 3);
    }

    /** "Cargo: X" e "Função: X" são os indicadores mais confiáveis. */
    private static final Pattern CARGO_EXPLICITO = Pattern.compile(
            "(?i)(?:cargo|fun[cç][aã]o)\\s*[:\\-–]\\s*([^\\n.!?;:|]{3,60})");

    /** Palavras que aparecem depois de "vaga" mas não são o cargo ("VAGA HOME OFFICE", "VAGA URGENTE"). */
    private static final Pattern GENERICO = Pattern.compile(
            "(de|para|em|no|na|emprego|empregos|aberta|abertas|disponive\\w*|urgente|home office|"
                    + "100% remot\\w*|remot\\w*|presencial|hibrid\\w*|imediata|temporaria|efetiva|clt|pcd|"
                    + "oportunidade|trabalho|nova|novas|do dia|de emprego)(\\s+(urgente|imediata|aberta))?");

    /** Título curto para mostrar na lista. Nunca devolve vazio. */
    public static String titulo(String texto) {
        String limpo = semEnfeites(texto);

        String explicito = primeiroCargoValido(CARGO_EXPLICITO.matcher(limpo));
        if (explicito != null) {
            return "Vaga: " + explicito;
        }
        String cargo = primeiroCargoValido(CARGO.matcher(limpo));
        if (cargo != null) {
            return "Vaga: " + cargo;
        }

        // Cabeçalho "Vaga de emprego: X" (o cargo vem depois dos dois-pontos) ou
        // cabeçalho genérico "VAGA HOME OFFICE" (o cargo vem na linha seguinte).
        String[] linhas = limpo.split("\\n");
        for (int i = 0; i < linhas.length; i++) {
            if (PALAVRAS_FORTES.matcher(Textos.normalizar(linhas[i])).find()) {
                int doisPontos = linhas[i].indexOf(':');
                if (doisPontos > 0) {
                    String depois = primeiroCargoValido(
                            Pattern.compile("^\\s*([^\\n.!?;|]{3,60})").matcher(linhas[i].substring(doisPontos + 1)));
                    if (depois != null) {
                        return "Vaga: " + depois;
                    }
                }
                String seguinte = proximaLinhaUtil(linhas, i + 1);
                if (seguinte != null) {
                    return "Vaga: " + primeiraMaiuscula(seguinte);
                }
            }
        }
        for (String linha : linhas) {
            String l = linha.trim();
            if (l.length() >= 4) {
                return l.length() > 80 ? l.substring(0, 77) + "…" : l;
            }
        }
        return "Vaga divulgada no grupo";
    }

    private static String primeiroCargoValido(Matcher m) {
        while (m.find()) {
            String cargo = m.group(1).trim().replaceAll("[\\s\\-–]+$", "");
            if (cargo.length() >= 3 && !GENERICO.matcher(Textos.normalizar(cargo)).matches()) {
                return primeiraMaiuscula(cargo);
            }
        }
        return null;
    }

    /** Próxima linha que parece um nome de cargo (curta, sem ser "Requisitos:" etc.). */
    private static String proximaLinhaUtil(String[] linhas, int inicio) {
        for (int i = inicio; i < linhas.length; i++) {
            String l = linhas[i].trim();
            if (l.isEmpty()) {
                continue;
            }
            String n = Textos.normalizar(l);
            boolean ehRotulo = l.endsWith(":") || PALAVRAS_APOIO.matcher(n).lookingAt();
            boolean ehGenerico = GENERICO.matcher(n).matches();
            if (l.length() >= 3 && l.length() <= 60 && !ehRotulo && !ehGenerico) {
                return l;
            }
            if (ehRotulo) {
                return null; // chegou nos requisitos sem achar o cargo
            }
        }
        return null;
    }

    /** O texto menciona Corumbá ou Ladário (MS)? */
    public static boolean citaCorumba(String texto) {
        String t = Textos.normalizar(texto);
        return (t.contains("corumba") || t.contains("ladario")) && !t.contains("corumba de goias");
    }

    /** Remove emojis, asteriscos e sublinhados de formatação do WhatsApp. */
    static String semEnfeites(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replaceAll("[*_~`]", "")
                .replaceAll("[^\\p{L}\\p{N}\\p{P}\\p{Zs}\\n$+@/]", "")
                .replaceAll("[ \\t]+", " ");
    }

    private static String primeiraMaiuscula(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
