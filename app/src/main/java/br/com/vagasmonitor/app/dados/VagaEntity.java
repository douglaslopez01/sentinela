package br.com.vagasmonitor.app.dados;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import br.com.vagasmonitor.core.filtro.DetectorDeVaga;
import br.com.vagasmonitor.core.modelo.Categoria;
import br.com.vagasmonitor.core.modelo.Modalidade;
import br.com.vagasmonitor.core.modelo.Vaga;

/** Linha da tabela "vagas" no banco local do celular. */
@Entity(tableName = "vagas")
public class VagaEntity {

    @PrimaryKey
    @NonNull
    public String id = "";

    public String titulo;
    public String empresa;
    public String local;
    /** Nome do enum {@link br.com.vagasmonitor.core.modelo.Modalidade}. */
    public String modalidade;
    /** Nome do enum {@link br.com.vagasmonitor.core.modelo.Categoria}. */
    public String categoria;
    public String fonte;
    public String url;

    public long publicadaEm;
    /** Quando o app viu a vaga pela primeira vez. */
    public long encontradaEm;
    /** Última vez que a vaga ainda estava publicada na fonte. */
    public long vistaNaFonteEm;

    /** Ainda não foi vista pelo usuário. */
    public boolean nova;
    public boolean favorita;

    /** Só WhatsApp: mensagem completa (ou texto lido do print). */
    public String texto;
    /** Só WhatsApp: caminho do print salvo dentro do app (null = mensagem de texto). */
    public String imagem;

    public boolean ehDoWhatsApp() {
        return Categoria.WHATSAPP.name().equals(categoria);
    }

    /** Cria a vaga a partir de uma mensagem/print de grupo do WhatsApp. */
    public static VagaEntity doWhatsApp(String id, String grupo, String remetente,
                                       String texto, String imagem, long agora) {
        VagaEntity e = new VagaEntity();
        e.id = id;
        e.titulo = DetectorDeVaga.titulo(texto);
        boolean temRemetente = remetente != null && !remetente.trim().isEmpty();
        e.empresa = temRemetente ? grupo + " · " + remetente.trim() : grupo;
        e.local = DetectorDeVaga.citaCorumba(texto) ? "Corumbá - MS" : "";
        e.modalidade = Modalidade.deTexto(texto).name();
        e.categoria = Categoria.WHATSAPP.name();
        e.fonte = imagem == null ? "WhatsApp" : "WhatsApp · print";
        e.url = "";
        e.publicadaEm = agora;
        e.encontradaEm = agora;
        e.vistaNaFonteEm = agora;
        e.nova = true;
        e.texto = texto;
        e.imagem = imagem;
        return e;
    }

    public static VagaEntity de(Vaga v, long agora) {
        VagaEntity e = new VagaEntity();
        e.id = v.getId();
        e.titulo = v.getTitulo();
        e.empresa = v.getEmpresa();
        e.local = v.getLocal();
        e.modalidade = v.getModalidade().name();
        e.categoria = v.getCategoria().name();
        e.fonte = v.getFonte();
        e.url = v.getUrl();
        e.publicadaEm = v.getPublicadaEm();
        e.encontradaEm = agora;
        e.vistaNaFonteEm = agora;
        e.nova = true;
        e.favorita = false;
        return e;
    }

    /** Usado pela lista para saber se precisa redesenhar o item. */
    public boolean mesmoConteudo(VagaEntity o) {
        return id.equals(o.id) && nova == o.nova && favorita == o.favorita
                && eq(titulo, o.titulo) && eq(local, o.local) && publicadaEm == o.publicadaEm;
    }

    private static boolean eq(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }
}
