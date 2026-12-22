package br.com.farmaciasaoluis.comum;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.util.Textos;

/** Números, datas e textos usados em todo o sistema (sem banco). */
class UtilitariosTest {

    private static BigDecimal n(String valor) {
        return new BigDecimal(valor);
    }

    @Test
    void dinheiroArredondaMeioCentavoParaCima() {
        assertThat(Dinheiro.centavos(n("12.345"))).isEqualTo(1235);
        assertThat(Dinheiro.centavos(n("1.005"))).isEqualTo(101); // com double daria 100
        assertThat(Dinheiro.centavos(null)).isZero();
        assertThat(Dinheiro.reais(1235)).isEqualTo(n("12.35"));
        assertThat(Dinheiro.valor(n("0.125"))).isEqualTo(n("0.13"));
        assertThat(Dinheiro.custo(n("2.123456"))).isEqualTo(n("2.1235"));
        assertThat(Dinheiro.valor(null)).isNull();
    }

    @Test
    void percentuaisERateiosFechamEmCentavos() {
        assertThat(Dinheiro.percentual(890, n("10"))).isEqualTo(89);
        assertThat(Dinheiro.percentual(885, n("90"))).isEqualTo(797);
        assertThat(Dinheiro.percentual(1000, n("3.49"))).isEqualTo(35);
        assertThat(Dinheiro.proporcao(1000, 1, 3)).isEqualTo(333);
        assertThat(Dinheiro.vezes(n("0.1"), 3)).isEqualByComparingTo("0.3");
    }

    @Test
    void somaMesesPassandoOQueSobraParaOMesSeguinte() {
        assertThat(Datas.somaMeses("2027-01-31", 1)).isEqualTo("2027-03-03");
        assertThat(Datas.somaMeses("2027-01-10", 2)).isEqualTo("2027-03-10");
        assertThat(Datas.somaDias("2027-12-31T10:00:00Z", 1)).isEqualTo("2028-01-01");
        assertThat(Datas.dia("2027-05-04T13:00:00.000Z")).isEqualTo("2027-05-04");
        // 22h do dia 31 na farmácia já é dia 1º em UTC: a venda continua sendo do dia 31.
        assertThat(Datas.dia(Instant.parse("2027-01-01T01:00:00Z"))).isEqualTo(LocalDate.of(2026, 12, 31));
    }

    @Test
    void limpaTextosVindosDasPlanilhas() {
        assertThat(Textos.aparar("\u00A0 Dipirona \t")).isEqualTo("Dipirona");
        assertThat(Textos.somenteNumeros("11.222.333/0001-81")).isEqualTo("11222333000181");
        assertThat(Textos.somenteNumeros("---")).isNull();
        assertThat(Textos.de(n("1.0"))).isEqualTo("1");
    }
}
