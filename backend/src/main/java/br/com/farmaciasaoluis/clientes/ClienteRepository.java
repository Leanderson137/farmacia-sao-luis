package br.com.farmaciasaoluis.clientes;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

/** Acesso aos clientes. O Spring cria as consultas a partir do nome dos métodos. */
interface ClienteRepository extends JpaRepository<ClienteEntity, UUID> {

    Optional<ClienteEntity> findByCpf(String cpf);

    boolean existsByCpf(String cpf);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select c from ClienteEntity c where c.id = :id")
    Optional<ClienteEntity> buscarParaLer(UUID id);
}
