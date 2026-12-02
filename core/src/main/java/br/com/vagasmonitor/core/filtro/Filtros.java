package br.com.vagasmonitor.core.filtro;

import java.util.concurrent.TimeUnit;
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

    /** Vaga de estágio (ou programa equivalente). */
    private static final Pattern ESTAGIO = Pattern.compile(
            "\\b(estagi\\w*|intern|internship|trainee|aprendiz|bolsista)\\b");

    /**
     * Vaga júnior / de entrada.
     * O "i" isolado cobre títulos como "Desenvolvedor Full Stack I" (nível 1).
     */
    private static final Pattern JUNIOR = Pattern.compile(
            "\\b(jr|junior|associate|entry[- ]level|early[- ]career|new grad\\w*|iniciante|primeiro emprego|graduate|"
                    + "recem[- ]formad\\w*|i)\\b");

    private static final Pattern JUNIOR_EXPLICITO = Pattern.compile("\\b(jr|junior)\\b");

    /** Nível sênior / liderança: descarta a vaga mesmo se o título também citar "júnior". */
    private static final Pattern NIVEL_SENIOR = Pattern.compile(
            "\\b(senior|sr|especialista|lider|lead|tech lead|staff|principal|coordenador\\w*|gerente|head|"
                    + "arquitet\\w*|manager)\\b|\\b(iii|iv)\\b");

    /** Nível pleno: descarta, a não ser que o título também aceite júnior ("Júnior/Pleno"). */
    private static final Pattern NIVEL_PLENO = Pattern.compile(
            "\\b(pleno|pl|ii|experienced|experiente|mid[- ]level)\\b");

    /** Palavras que indicam vaga de desenvolvimento / tecnologia. */
    private static final Pattern AREA_DEV = Pattern.compile(
            "\\b(desenvolv\\w*|developer|dev|devs|programador\\w*|programacao|software|"
                    + "front[- ]?end|back[- ]?end|full[- ]?stack|mobile|android|ios|flutter|react\\w*|"
                    + "angular|vue|node\\w*|java|spring|javascript|typescript|python|php|golang|go|kotlin|swift|"
                    + "\\.net|dotnet|c#|ruby|rails|sql|dados|data|qa|testes?|quality|devops|cloud|"
                    + "sistemas|web|ti|tecnologia|informatica|rpa|engenharia de software|"
                    + "inteligencia artificial|aprendizado de maquina|machine learning|vibe coding|coding|"
                    + "(software|systems?|web|it system|application) development)\\b");

    /**
     * Títulos com "desenvolvimento" que NÃO são de programação
     * ("Desenvolvimento Imobiliário", "P&D - Orgânicos", "Desenvolvimento de Produtos").
     * Só descartam a vaga se o título não citar nada claramente de software.
     */
    private static final Pattern OUTRA_AREA = Pattern.compile(
            "\\b(imobiliari\\w*|organic\\w*|negocios|comercial|vendas|marketing|web analytics|recursos humanos|"
                    + "desenvolvimento (de |do |da )?(produtos?|mercado|pessoas|talentos|lideranca|fornecedores)|"
                    + "desenvolvimento (humano|organizacional|rural|social|urbano|sustentavel|territorial)|"
                    + "pesquisa (e |& )?desenvolvimento|p&d|eletric\\w*|mecanic\\w*|civil|quimic\\w*|"
                    + "alimentos|cosmetic\\w*|juridic\\w*|contab\\w*|financeir\\w*|logistic\\w*|controladoria|"
                    + "privacidade|lgpd|compliance|consultor\\w*|sap|business development|bdr|sdr|inside sales)\\b");

    /** Sinal claro de vaga de software (vence o {@link #OUTRA_AREA}). */
    private static final Pattern SOFTWARE = Pattern.compile(
            "\\b(software|programador\\w*|programacao|developer|desenvolvedor\\w*|desenvolvedora|"
                    + "desenvolvimento (de |em )?(software|sistemas|web|mobile|aplicac\\w*|apps?)|"
                    + "java|spring|javascript|typescript|python|php|golang|kotlin|\\.net|c#|"
                    + "front[- ]?end|back[- ]?end|full[- ]?stack|inteligencia artificial|aprendizado de maquina|"
                    + "machine learning|(software|systems?|web|it system|application) development)\\b");

    /**
     * Áreas de TI que não são desenvolvimento (suporte, infraestrutura...). Descartam a vaga,
     * a não ser que o título cite software claramente ("Java Analista de Aplicação/Suporte").
     */
    private static final Pattern TI_NAO_DEV = Pattern.compile(
            "\\b(suporte|help ?desk|service ?desk|governanca|infraestrutura|redes|telecom\\w*|"
                    + "tecnico de informatica|hardware verification)\\b");

    /** Anúncios em massa de agências ("Go Engineer - Remote Work | REF#308540"): quase sempre sêniores. */
    private static final Pattern ANUNCIO_DE_AGENCIA = Pattern.compile("\\bref\\s*#\\s*\\d+");

    /** "... - Remote Work": padrão de agências; sem nível no título, costuma ser vaga experiente. */
    private static final Pattern REMOTE_WORK = Pattern.compile("\\bremote work\\b");

    /** Vagas publicadas há mais tempo que isso já não entram no painel Dev (provavelmente paradas). */
    public static final int DIAS_MAXIMOS_DEV = 90;
    /** Na Gupy a vaga só aparece na busca enquanto está aberta, e muitas ficam abertas por meses. */
    static final int DIAS_MAXIMOS_GUPY = 365;
    /** No GitHub a vaga é uma "issue" aberta: fica até a empresa fechar. */
    static final int DIAS_MAXIMOS_GITHUB = 180;

    /** Vagas de Java e do ecossistema dele (a tecnologia principal do usuário). */
    private static final Pattern JAVA = Pattern.compile(
            "\\b(java|spring|spring ?boot|jvm|quarkus|micronaut|jakarta|j2ee|jee)\\b");

    // ----- regras por título (usadas pelos filtros e também pelo site) -----

    /** O título cita Java (ou Spring, Quarkus...)? "JavaScript" não conta. */
    public static boolean citaJava(String titulo) {
        return JAVA.matcher(Textos.normalizar(titulo)).find();
    }

    /** "estagio", "junior" ou "" (não informado no título). "Júnior/Trainee" conta como júnior. */
    public static String nivel(String titulo) {
        String t = Textos.normalizar(titulo);
        if (JUNIOR_EXPLICITO.matcher(t).find()) {
            return "junior";
        }
        if (ESTAGIO.matcher(t).find()) {
            return "estagio";
        }
        return JUNIOR.matcher(t).find() ? "junior" : "";
    }

    /** Título é de vaga de desenvolvimento (e não de outra área que usa "desenvolvimento")? */
    static boolean tituloDeDev(String titulo) {
        String t = Textos.normalizar(titulo);
        if (!AREA_DEV.matcher(t).find() || ANUNCIO_DE_AGENCIA.matcher(t).find()) {
            return false;
        }
        boolean software = SOFTWARE.matcher(t).find();
        if (TI_NAO_DEV.matcher(t).find() && !software) {
            return false;
        }
        return !OUTRA_AREA.matcher(t).find() || software;
    }

    /** Título de nível inicial: estágio ou júnior, e não sênior (aceita "Júnior/Pleno"). */
    static boolean tituloNivelInicial(String titulo) {
        String t = Textos.normalizar(titulo);
        boolean inicial = ESTAGIO.matcher(t).find() || JUNIOR.matcher(t).find();
        return inicial && !NIVEL_SENIOR.matcher(t).find();
    }

    /** Título sem nenhum nível (nem inicial, nem pleno, nem sênior). */
    private static boolean tituloSemNivel(String titulo) {
        String t = Textos.normalizar(titulo);
        return !ESTAGIO.matcher(t).find() && !JUNIOR.matcher(t).find()
                && !NIVEL_PLENO.matcher(t).find() && !NIVEL_SENIOR.matcher(t).find();
    }

    /**
     * Regra geral do painel Dev: vaga de desenvolvimento, de estágio ou júnior.
     * Uma vaga sem nível no título só entra se for de Java (quando o site já
     * filtrou por "nível inicial", como o LinkedIn).
     */
    public static boolean perfilDev(String titulo, boolean siteJaFiltrouNivel) {
        if (!tituloDeDev(titulo)) {
            return false;
        }
        if (tituloNivelInicial(titulo)) {
            return true;
        }
        return siteJaFiltrouNivel && tituloSemNivel(titulo) && citaJava(titulo)
                && !REMOTE_WORK.matcher(Textos.normalizar(titulo)).find();
    }

    /**
     * Até quantos dias depois de publicada a vaga ainda conta, conforme a fonte:
     * Gupy e GitHub só listam vagas abertas (que podem durar meses); nas outras, 90 dias.
     */
    public static int diasMaximos(String fonte) {
        String f = fonte == null ? "" : fonte;
        if (f.startsWith("Gupy")) {
            return DIAS_MAXIMOS_GUPY;
        }
        return f.startsWith("GitHub") ? DIAS_MAXIMOS_GITHUB : DIAS_MAXIMOS_DEV;
    }

    /** Data de publicação dentro do limite (0 = data desconhecida, aceita). */
    public static boolean publicacaoRecente(long publicadaEmMillis, long agoraMillis, int dias) {
        return publicadaEmMillis <= 0
                || publicadaEmMillis >= agoraMillis - TimeUnit.DAYS.toMillis(dias);
    }

    /** Data de publicação dentro do limite padrão de {@link #DIAS_MAXIMOS_DEV} dias. */
    public static boolean publicacaoRecente(long publicadaEmMillis, long agoraMillis) {
        return publicacaoRecente(publicadaEmMillis, agoraMillis, DIAS_MAXIMOS_DEV);
    }

    /** Descarta vagas publicadas há tempo demais para a fonte delas (ver {@link #diasMaximos}). */
    public static FiltroVaga recente() {
        return vaga -> publicacaoRecente(vaga.getPublicadaEm(), System.currentTimeMillis(), diasMaximos(vaga.getFonte()));
    }

    // ----- filtros prontos -----

    /** Aceita apenas títulos de nível inicial (júnior, estágio, trainee) e não sêniores. */
    public static FiltroVaga nivelInicial() {
        return vaga -> tituloNivelInicial(vaga.getTitulo());
    }

    /** Aceita apenas vagas da área de desenvolvimento (descarta suporte, P&D de outras áreas, agências). */
    public static FiltroVaga areaDev() {
        return vaga -> tituloDeDev(vaga.getTitulo());
    }

    /**
     * Para sites que já filtram por "estágio/júnior" (LinkedIn): aceita títulos de nível inicial
     * e, sem nível no título, só os de Java.
     */
    public static FiltroVaga devSiteJaFiltrouNivel() {
        return vaga -> perfilDev(vaga.getTitulo(), true);
    }

    /** Aceita apenas vagas 100% remotas (home office). */
    public static FiltroVaga homeOffice() {
        return vaga -> vaga.getModalidade() == Modalidade.REMOTO;
    }

    /** Aceita só vagas de uma destas empresas (comparação sem acento e sem maiúsculas, por trecho do nome). */
    public static FiltroVaga daEmpresa(String... nomes) {
        return vaga -> {
            String empresa = Textos.normalizar(vaga.getEmpresa());
            for (String nome : nomes) {
                if (!empresa.isEmpty() && empresa.contains(Textos.normalizar(nome))) {
                    return true;
                }
            }
            return false;
        };
    }

    /** Dev de estágio/júnior publicada nos últimos 90 dias, em qualquer modalidade (para empresas vigiadas). */
    public static FiltroVaga devNivelInicial() {
        return areaDev().e(nivelInicial()).e(recente());
    }

    /** Dev júnior/estágio em home office, publicada nos últimos 90 dias — a regra do painel "Dev Remoto". */
    public static FiltroVaga devJuniorHomeOffice() {
        return areaDev().e(nivelInicial()).e(homeOffice()).e(recente());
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
