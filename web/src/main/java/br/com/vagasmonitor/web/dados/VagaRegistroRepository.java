package br.com.vagasmonitor.web.dados;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Consultas ao banco de vagas. */
public interface VagaRegistroRepository extends JpaRepository<VagaRegistro, String> {

    String ORDEM = " ORDER BY v.nova DESC, CASE WHEN v.publicadaEm > 0 THEN v.publicadaEm ELSE v.encontradaEm END DESC";

    @Query("SELECT v FROM VagaRegistro v WHERE v.categoria = ?1" + ORDEM)
    List<VagaRegistro> listarPorCategoria(String categoria);

    @Query("SELECT v FROM VagaRegistro v WHERE v.favorita = true" + ORDEM)
    List<VagaRegistro> listarFavoritas();

    long countByCategoriaAndNovaTrue(String categoria);

    @Query("SELECT v.id FROM VagaRegistro v")
    List<String> listarIds();

    @Modifying
    @Query("UPDATE VagaRegistro v SET v.vistaNaFonteEm = ?2 WHERE v.id IN ?1")
    int marcarAindaPublicadas(Collection<String> ids, long agora);

    @Modifying
    @Query("DELETE FROM VagaRegistro v WHERE v.favorita = false AND v.categoria <> 'WHATSAPP' AND v.vistaNaFonteEm < ?1")
    int removerEncerradas(long limite);

    @Query("SELECT v.imagem FROM VagaRegistro v WHERE v.categoria = 'WHATSAPP' AND v.favorita = false "
            + "AND v.encontradaEm < ?1 AND v.imagem IS NOT NULL")
    List<String> imagensWhatsAppAntigas(long limite);

    @Modifying
    @Query("DELETE FROM VagaRegistro v WHERE v.categoria = 'WHATSAPP' AND v.favorita = false AND v.encontradaEm < ?1")
    int removerWhatsAppAntigas(long limite);

    @Query("SELECT v.imagem FROM VagaRegistro v WHERE v.categoria = 'WHATSAPP' AND v.imagem IS NOT NULL")
    List<String> todasImagensWhatsApp();

    @Modifying
    @Query("DELETE FROM VagaRegistro v WHERE v.categoria = 'WHATSAPP'")
    int removerTodasWhatsApp();

    @Modifying
    @Query("UPDATE VagaRegistro v SET v.nova = false WHERE v.categoria = ?1")
    int marcarCategoriaVista(String categoria);
}
