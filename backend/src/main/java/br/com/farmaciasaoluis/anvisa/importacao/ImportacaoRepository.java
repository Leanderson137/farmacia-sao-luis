package br.com.farmaciasaoluis.anvisa.importacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

/**
 * Registro das importações e a troca das tabelas de referência. Cada importação troca a tabela inteira
 * (dezenas de milhares de linhas), por isso as linhas vão em lotes de JSON direto para o banco.
 */
interface ImportacaoRepository extends JpaRepository<ImportacaoEntity, String> {

    @Modifying(flushAutomatically = true)
    @NativeQuery("DELETE FROM medicine_catalog")
    int apagarListaDePrecos();

    @Modifying(flushAutomatically = true)
    @NativeQuery("INSERT INTO medicine_catalog SELECT * FROM json_populate_recordset(NULL::medicine_catalog, CAST(:linhas AS json))")
    int inserirListaDePrecos(String linhas);

    @Modifying(flushAutomatically = true)
    @NativeQuery("DELETE FROM anvisa_registrations")
    int apagarRegistros();

    @Modifying(flushAutomatically = true)
    @NativeQuery("INSERT INTO anvisa_registrations SELECT * FROM json_populate_recordset(NULL::anvisa_registrations, CAST(:linhas AS json))")
    int inserirRegistros(String linhas);
}
