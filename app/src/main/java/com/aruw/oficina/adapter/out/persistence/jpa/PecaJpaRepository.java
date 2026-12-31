package com.aruw.oficina.adapter.out.persistence.jpa;

import com.aruw.oficina.adapter.out.persistence.entity.PecaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface PecaJpaRepository extends JpaRepository<PecaEntity, UUID> {

    boolean existsByCodigo(String codigo);

    /** Mesma regra de Peca.abaixoDoMinimo(). */
    @Query("select p from PecaEntity p where p.quantidadeEstoque <= p.estoqueMinimo")
    Page<PecaEntity> findAbaixoDoMinimo(Pageable pagina);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PecaEntity p where p.id = :id")
    Optional<PecaEntity> findByIdComBloqueio(UUID id);
}
