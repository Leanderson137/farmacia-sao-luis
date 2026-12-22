package br.com.farmaciasaoluis.anvisa.importacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import br.com.farmaciasaoluis.comum.erro.ApiException;

/** A leitura dos arquivos da CMED (.xlsx) e da ANVISA (.csv), sem banco. */
class LeituraDasTabelasTest {

    private static final BigDecimal VINTE = BigDecimal.valueOf(20);

    private static byte[] planilha(Object[]... linhas) throws IOException {
        try (XSSFWorkbook arquivo = new XSSFWorkbook(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            Sheet aba = arquivo.createSheet("Lista");
            for (int i = 0; i < linhas.length; i++) {
                Row linha = aba.createRow(i);
                for (int j = 0; j < linhas[i].length; j++) {
                    if (linhas[i][j] instanceof Number numero) linha.createCell(j).setCellValue(numero.doubleValue());
                    else if (linhas[i][j] != null) linha.createCell(j).setCellValue(linhas[i][j].toString());
                }
            }
            arquivo.write(saida);
            return saida.toByteArray();
        }
    }

    private static final Object[] CABECALHO = {"SUBSTÂNCIA", "CNPJ", "CÓDIGO GGREM", "REGISTRO", "EAN 1", "PRODUTO", "PF 20 %", "PMC 20 %",
        "TARJA", "COMERCIALIZAÇÃO 2025"};

    @Test
    void leAListaDaCmed() throws IOException {
        ListaDaCmed.Conteudo lista = ListaDaCmed.ler(planilha(
            new Object[] {"Publicada em 10/12/2026"},
            CABECALHO,
            new Object[] {"DIPIRONA ; CAFEÍNA", "00.000.000/0001-91", "500", "1.2345.6789.001-1", "7891000000017", "REMÉDIO A", 10.5, "13,99", "Tarja Vermelha(*)", "Sim"},
            new Object[] {"X", "-", "501", null, "123", "REMÉDIO B", "1.234,56", "-", null, "Não"},
            new Object[] {"repetido", null, "500", null, null, "OUTRO", 1, 1, null, null}), VINTE);
        assertThat(lista.publicadaEm()).isEqualTo("10/12/2026");
        assertThat(lista.temPmc()).isTrue();
        assertThat(lista.linhas()).hasSize(2);
        Map<String, Object> a = lista.linhas().getFirst();
        assertThat(a).containsEntry("substance", "DIPIRONA + CAFEÍNA").containsEntry("laboratory_cnpj", "00000000000191")
            .containsEntry("registration", "1234567890011").containsEntry("product_registration", "123456789")
            .containsEntry("ean1", "7891000000017").containsEntry("tarja", "Tarja Vermelha").containsEntry("marketed_last_year", true);
        assertThat((BigDecimal) a.get("pf")).isEqualByComparingTo("10.5");
        assertThat((BigDecimal) a.get("pmc")).isEqualByComparingTo("13.99");
        Map<String, Object> b = lista.linhas().get(1);
        assertThat(b).containsEntry("ean1", null).containsEntry("laboratory_cnpj", null).containsEntry("pmc", null).containsEntry("marketed_last_year", false);
        assertThat((BigDecimal) b.get("pf")).isEqualByComparingTo("1234.56");
    }

    @Test
    void planilhaErradaExplicaOMotivo() throws IOException {
        byte[] outraAliquota = planilha(CABECALHO, new Object[] {"X", null, "1", null, null, "A", 1, 1, null, null});
        assertThatThrownBy(() -> ListaDaCmed.ler(outraAliquota, BigDecimal.valueOf(17))).isInstanceOf(ApiException.class).hasMessageContaining("PF 17 %");
        byte[] qualquer = planilha(new Object[] {"Nome", "Preço"});
        assertThatThrownBy(() -> ListaDaCmed.ler(qualquer, VINTE)).hasMessageContaining("CÓDIGO GGREM");
        assertThatThrownBy(() -> ListaDaCmed.ler("PK estragado".getBytes(StandardCharsets.UTF_8), VINTE)).hasMessageContaining(".xlsx válido");
    }

    @Test
    void entreRegistrosRepetidosFicaOAtivoEOMaisRecente() {
        String csv = """
            NUMERO_REGISTRO_PRODUTO;NOME_PRODUTO;SITUACAO_REGISTRO;DATA_FINALIZACAO_PROCESSO;DATA_VENCIMENTO_REGISTRO;PRINCIPIO_ATIVO;EMPRESA_DETENTORA_REGISTRO
            1.0000.0001;"VELHO; ANTIGO";Ativo;01/01/2020;122030;CLONAZEPAM (LISTA B 1);12345678000190 - LABORATÓRIO X
            100000001;NOVO;Ativo;01/01/2024;122030;CLONAZEPAM (LISTA B 1);12345678000190 - LABORATÓRIO X
            100000001;CADUCO;Caduco/Cancelado;01/01/2026;;;
            ;SEM NUMERO;Ativo;;;;
            2;;Inativo;;;;
            """;
        byte[] arquivo = csv.getBytes(StandardCharsets.ISO_8859_1);
        assertThat(RegistrosDaAnvisa.reconhece(arquivo)).isTrue();
        List<Map<String, Object>> linhas = RegistrosDaAnvisa.ler(arquivo);
        assertThat(linhas).hasSize(2);
        assertThat(linhas.getFirst()).containsEntry("product_name", "NOVO").containsEntry("control_list", "B1")
            .containsEntry("holder", "LABORATÓRIO X").containsEntry("expires_on", "12/2030");
        assertThat(linhas.get(1)).containsEntry("product_name", "(sem nome)").containsEntry("holder", null);
        assertThat(RegistrosDaAnvisa.campos("a;\"b;c\";\"d\"\"e\"", ';')).containsExactly("a", "b;c", "d\"e");
    }
}
