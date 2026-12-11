package br.com.ifba.infrastructure.util;

/**
 * Validação de CPF e CNPJ pelos dígitos verificadores (módulo 11),
 * sem dependência de biblioteca externa.
 */
public final class DocumentoValidator {

    private DocumentoValidator() {
    }

    public static boolean isValido(final String documento) {
        if (documento == null) {
            return false;
        }
        String digitos = documento.replaceAll("\\D", "");
        if (digitos.length() == 11) {
            return isCpfValido(digitos);
        }
        if (digitos.length() == 14) {
            return isCnpjValido(digitos);
        }
        return false;
    }

    public static boolean isCpfValido(final String cpf) {
        if (cpf == null || !cpf.matches("\\d{11}") || todosIguais(cpf)) {
            return false;
        }
        int primeiroDv = calcularDigito(cpf, 9, 10);
        int segundoDv = calcularDigito(cpf, 10, 11);
        return cpf.charAt(9) - '0' == primeiroDv
                && cpf.charAt(10) - '0' == segundoDv;
    }

    public static boolean isCnpjValido(final String cnpj) {
        if (cnpj == null || !cnpj.matches("\\d{14}") || todosIguais(cnpj)) {
            return false;
        }
        int primeiroDv = calcularDigitoCnpj(cnpj, 12);
        int segundoDv = calcularDigitoCnpj(cnpj, 13);
        return cnpj.charAt(12) - '0' == primeiroDv
                && cnpj.charAt(13) - '0' == segundoDv;
    }

    private static int calcularDigito(final String cpf, final int quantidade, final int pesoInicial) {
        int soma = 0;
        int peso = pesoInicial;
        for (int i = 0; i < quantidade; i++) {
            soma += (cpf.charAt(i) - '0') * peso--;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static int calcularDigitoCnpj(final String cnpj, final int quantidade) {
        int[] pesos = quantidade == 12
                ? new int[]{5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2}
                : new int[]{6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (cnpj.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static boolean todosIguais(final String digitos) {
        return digitos.chars().distinct().count() == 1;
    }
}
