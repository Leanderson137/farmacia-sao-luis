package br.com.farmaciasaoluis.comum;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import br.com.farmaciasaoluis.comum.validacao.Cnpj;
import br.com.farmaciasaoluis.comum.validacao.Cpf;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

/** As regras de CPF e CNPJ usadas nos Requests (sem banco). */
class ValidacaoTest {

    private static final ValidatorFactory fabrica = Validation.buildDefaultValidatorFactory();

    record ComCpf(@Cpf String cpf) {
    }

    /** O @Cnpj confere os dígitos verificadores; o formato (14 números) é do @Digitos, que vem junto nos Requests. */
    record ComCnpj(@Cnpj String cnpj) {
    }

    private static boolean cpfValido(String cpf) {
        return fabrica.getValidator().validate(new ComCpf(cpf)).isEmpty();
    }

    private static boolean cnpjValido(String cnpj) {
        return fabrica.getValidator().validate(new ComCnpj(cnpj)).isEmpty();
    }

    @AfterAll
    static void fechar() {
        fabrica.close();
    }

    @Test
    void cpfAceitaComOuSemPontuacao() {
        assertThat(cpfValido("529.982.247-25")).isTrue();
        assertThat(cpfValido("52998224725")).isTrue();
    }

    @Test
    void cpfRecusaDigitoErradoSequenciaRepetidaEVazio() {
        assertThat(cpfValido("529.982.247-24")).isFalse();
        assertThat(cpfValido("111.111.111-11")).isFalse();
        assertThat(cpfValido("123")).isFalse();
        assertThat(cpfValido(null)).isFalse();
    }

    @Test
    void cnpjConfereOsDigitosVerificadores() {
        assertThat(cnpjValido("11222333000181")).isTrue();
        assertThat(cnpjValido("11222333000182")).isFalse();
        assertThat(cnpjValido("00000000000000")).isFalse();
    }

    @Test
    void cnpjVazioFicaParaAsOutrasRegras() {
        assertThat(cnpjValido(null)).isTrue();
    }
}
