package com.indicadorescredito.clientes.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Checksum mod-11 real — @NotBlank cuida de presença, esta classe só valida o dígito verificador. */
public class CpfValidator implements ConstraintValidator<Cpf, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }

        String digitos = value.replaceAll("\\D", "");
        if (digitos.length() != 11 || digitos.chars().distinct().count() == 1) {
            return false;
        }

        int[] cpf = digitos.chars().map(c -> c - '0').toArray();
        return cpf[9] == digitoVerificador(cpf, 9) && cpf[10] == digitoVerificador(cpf, 10);
    }

    private int digitoVerificador(int[] cpf, int quantidadeDigitos) {
        int peso = quantidadeDigitos + 1;
        int soma = 0;
        for (int i = 0; i < quantidadeDigitos; i++) {
            soma += cpf[i] * peso--;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
