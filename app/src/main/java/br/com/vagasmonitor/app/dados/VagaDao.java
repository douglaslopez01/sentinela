package br.com.vagasmonitor.app.dados;

import java.util.List;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

/** Consultas ao banco de vagas. */
@Dao
public interface VagaDao {

    /** Novas primeiro; depois as mais recentes. */
    String ORDEM = " ORDER BY nova DESC, CASE WHEN publicadaEm > 0 THEN publicadaEm ELSE encontradaEm END DESC";

    @Query("SELECT * FROM vagas WHERE categoria = :categoria" + ORDEM)
    LiveData<List<VagaEntity>> listarPorCategoria(String categoria);

    @Query("SELECT * FROM vagas WHERE favorita = 1" + ORDEM)
    LiveData<List<VagaEntity>> listarFavoritas();

    @Query("SELECT COUNT(*) FROM vagas WHERE nova = 1 AND categoria = :categoria")
    LiveData<Integer> contarNovas(String categoria);

    @Query("SELECT id FROM vagas")
    List<String> listarIds();

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void inserir(List<VagaEntity> vagas);

    /** @return -1 se a vaga já existia (mesmo id) */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long inserirUma(VagaEntity vaga);

    @Query("UPDATE vagas SET vistaNaFonteEm = :agora WHERE id IN (:ids)")
    void marcarAindaPublicadas(List<String> ids, long agora);

    /**
     * Apaga vagas de sites que sumiram das fontes há tempo (provavelmente encerradas),
     * exceto favoritas. Vagas do WhatsApp têm regra própria.
     */
    @Query("DELETE FROM vagas WHERE favorita = 0 AND categoria != 'WHATSAPP' AND vistaNaFonteEm < :limite")
    int removerEncerradas(long limite);

    @Query("SELECT imagem FROM vagas WHERE categoria = 'WHATSAPP' AND favorita = 0 "
            + "AND encontradaEm < :limite AND imagem IS NOT NULL")
    List<String> imagensWhatsAppAntigas(long limite);

    @Query("DELETE FROM vagas WHERE categoria = 'WHATSAPP' AND favorita = 0 AND encontradaEm < :limite")
    int removerWhatsAppAntigas(long limite);

    @Query("UPDATE vagas SET favorita = :favorita WHERE id = :id")
    void definirFavorita(String id, boolean favorita);

    @Query("UPDATE vagas SET nova = 0 WHERE id = :id")
    void marcarVista(String id);

    @Query("UPDATE vagas SET nova = 0 WHERE categoria = :categoria")
    void marcarCategoriaVista(String categoria);

    @Query("UPDATE vagas SET nova = 0")
    void marcarTodasVistas();
}
