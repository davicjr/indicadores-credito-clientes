package com.indicadorescredito.clientes.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CpfValidatorTest {

    private final CpfValidator validator = new CpfValidator();

    @ParameterizedTest
    @ValueSource(strings = {"11144477735", "111.444.777-35", "12345678909", "123.456.789-09"})
    void aceitaCpfComChecksumValido(String cpf) {
        assertThat(validator.isValid(cpf, null)).isTrue();
    }

    @Test
    void rejeitaCpfComChecksumInvalido() {
        assertThat(validator.isValid("11144477736", null)).isFalse();
    }

    @Test
    void rejeitaCpfComTodosDigitosIguais() {
        assertThat(validator.isValid("11111111111", null)).isFalse();
    }

    @Test
    void rejeitaCpfComTamanhoErrado() {
        assertThat(validator.isValid("123456789", null)).isFalse();
        assertThat(validator.isValid("123456789012", null)).isFalse();
    }

    @Test
    void rejeitaCpfComLetras() {
        assertThat(validator.isValid("1114447773a", null)).isFalse();
    }

    @Test
    void aceitaNuloEBrancoDeixandoPraOutraAnotacaoDecidir() {
        assertThat(validator.isValid(null, null)).isTrue();
        assertThat(validator.isValid("", null)).isTrue();
    }
}
