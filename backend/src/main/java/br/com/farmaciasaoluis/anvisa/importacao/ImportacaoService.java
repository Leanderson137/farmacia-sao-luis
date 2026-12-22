package br.com.farmaciasaoluis.anvisa.importacao;

import static br.com.farmaciasaoluis.anvisa.TextosDaTabela.numero;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.farmaciasaoluis.anvisa.importacao.dto.ImportacaoResponse;
import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Importação das tabelas públicas de referência: a lista de preços da CMED ({@link ListaDaCmed}) e os registros de
 * medicamentos da ANVISA ({@link RegistrosDaAnvisa}). Cada importação substitui a tabela correspondente inteira.
 */
@Service
class ImportacaoService {

    private static final BigDecimal ALIQUOTA_PADRAO = BigDecimal.valueOf(20); // Ceará, desde 01/01/2024 (Lei 18.305/2023)
    private static final BigDecimal ALIQUOTA_MAXIMA = BigDecimal.valueOf(30);
    private static final int LOTE = 2000;

    private final ImportacaoRepository repository;
    private final AuditoriaService auditoria;
    private final JsonMapper json;
    private final TransactionTemplate transacao;

    ImportacaoService(ImportacaoRepository repository, AuditoriaService auditoria, JsonMapper json, TransactionTemplate transacao) {
        this.repository = repository;
        this.auditoria = auditoria;
        this.json = json;
        this.transacao = transacao;
    }

    /**
     * Reconhece o arquivo pelo conteúdo. A leitura fica fora da transação; só a troca da tabela é feita de uma vez:
     * se der erro no meio, a tabela anterior continua valendo.
     */
    ImportacaoResponse importar(byte[] arquivo, String nomeDoArquivo, String aliquotaInformada, UUID usuarioId) {
        if (arquivo == null || arquivo.length == 0) throw new ApiException("Envie o arquivo.");
        BigDecimal aliquota = aliquota(aliquotaInformada);
        String nome = nome(nomeDoArquivo);
        if (LeitorDeXlsx.reconhece(arquivo)) return listaDePrecos(ListaDaCmed.ler(arquivo, aliquota), nome, aliquota, usuarioId);
        if (RegistrosDaAnvisa.reconhece(arquivo)) return registros(RegistrosDaAnvisa.ler(arquivo), nome, usuarioId);
        throw new ApiException("Arquivo não reconhecido. Envie a lista de preços da CMED (.xlsx) ou os dados abertos de medicamentos da ANVISA (.csv).");
    }

    private static BigDecimal aliquota(String informada) {
        if (informada == null || informada.isEmpty()) return ALIQUOTA_PADRAO;
        BigDecimal aliquota = numero(informada.replace(".", ","));
        if (aliquota == null || aliquota.signum() < 0 || aliquota.compareTo(ALIQUOTA_MAXIMA) > 0) throw new ApiException("Alíquota de ICMS inválida.");
        return aliquota;
    }

    private static String nome(String informado) {
        if (informado == null || informado.isEmpty()) return "arquivo";
        return informado.length() > 200 ? informado.substring(0, 200) : informado;
    }

    private ImportacaoResponse listaDePrecos(ListaDaCmed.Conteudo lista, String nome, BigDecimal aliquota, UUID usuarioId) {
        transacao.executeWithoutResult(estado -> {
            repository.apagarListaDePrecos();
            emLotes(lista.linhas(), repository::inserirListaDePrecos);
            registrar("cmed_prices", nome, lista.linhas().size(), lista.publicadaEm(), aliquota, usuarioId);
        });
        return new ImportacaoResponse.ListaDePrecos("cmed_prices", lista.linhas().size(), lista.publicadaEm(), aliquota, lista.temPmc());
    }

    private ImportacaoResponse registros(List<Map<String, Object>> linhas, String nome, UUID usuarioId) {
        transacao.executeWithoutResult(estado -> {
            repository.apagarRegistros();
            emLotes(linhas, repository::inserirRegistros);
            registrar("anvisa_registrations", nome, linhas.size(), null, null, usuarioId);
        });
        return new ImportacaoResponse.Registros("anvisa_registrations", linhas.size(),
            linhas.stream().filter(linha -> "Ativo".equals(linha.get("status"))).count());
    }

    private void emLotes(List<Map<String, Object>> linhas, Consumer<String> inserir) {
        for (int inicio = 0; inicio < linhas.size(); inicio += LOTE) {
            inserir.accept(json.writeValueAsString(linhas.subList(inicio, Math.min(inicio + LOTE, linhas.size()))));
        }
    }

    private void registrar(String tipo, String nome, int quantidade, String publicadaEm, BigDecimal aliquota, UUID usuarioId) {
        ImportacaoEntity importacao = repository.findById(tipo).orElseGet(ImportacaoEntity::new);
        importacao.setTipo(tipo);
        importacao.setArquivo(nome);
        importacao.setLinhas(quantidade);
        importacao.setPublicadaEm(publicadaEm);
        importacao.setAliquotaDeIcms(aliquota);
        importacao.setImportadaEm(OffsetDateTime.now());
        importacao.setImportadaPor(usuarioId);
        repository.saveAndFlush(importacao);
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("kind", tipo);
        registro.put("fileName", nome);
        registro.put("rowCount", quantidade);
        registro.put("publishedAt", publicadaEm);
        registro.put("icmsRate", aliquota);
        auditoria.registrar(usuarioId, "import", "reference_table", null, null, registro);
    }
}
