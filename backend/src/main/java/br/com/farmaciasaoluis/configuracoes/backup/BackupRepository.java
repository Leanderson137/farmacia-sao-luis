package br.com.farmaciasaoluis.configuracoes.backup;

import org.springframework.data.jpa.repository.JpaRepository;

interface BackupRepository extends JpaRepository<BackupEntity, Short> {

    /** A configuração (cria a linha com os valores padrão se ainda não existir). */
    default BackupEntity configuracao() {
        return findById(BackupEntity.ID).orElseGet(() -> saveAndFlush(new BackupEntity()));
    }
}
