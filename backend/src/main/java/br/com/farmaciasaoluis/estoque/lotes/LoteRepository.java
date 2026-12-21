package br.com.farmaciasaoluis.estoque.lotes;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

/** Acesso aos lotes. Os métodos "ParaAlterar" travam o lote até o fim da transação (ninguém mais altera ao mesmo tempo). */
public interface LoteRepository extends JpaRepository<LoteEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LoteEntity l where l.id = :id")
    Optional<LoteEntity> buscarParaAlterar(UUID id);

    /** FEFO: lotes válidos com saldo, primeiro o que vence antes (travados para a baixa da venda). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select l from LoteEntity l
        where l.produtoId = :produtoId and l.quantidade > 0 and l.status <> 'discarded' and l.validade >= CURRENT_DATE
        order by l.validade asc, l.recebidoEm asc, l.id asc""")
    List<LoteEntity> lotesParaVenda(UUID produtoId);

    /** O lote do produto com esse número (cada produto tem números de lote únicos). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LoteEntity l where l.produtoId = :produtoId and l.numero = :numero")
    Optional<LoteEntity> buscarDoProdutoParaAlterar(UUID produtoId, String numero);
}
