package br.com.ifba.infrastructure;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.ifba.infrastructure.util.DocumentoValidator;
import org.junit.jupiter.api.Test;

class DocumentoValidatorTest {

    @Test
    void aceitaCpfECnpjValidos() {
        assertTrue(DocumentoValidator.isCpfValido("52998224725"));
        assertTrue(DocumentoValidator.isCpfValido("11144477735"));
        assertTrue(DocumentoValidator.isCnpjValido("11222333000181"));
        assertTrue(DocumentoValidator.isValido("529.982.247-25"));
        assertTrue(DocumentoValidator.isValido("11.222.333/0001-81"));
    }

    @Test
    void rejeitaDocumentosInvalidos() {
        assertFalse(DocumentoValidator.isCpfValido("00000000000"));
        assertFalse(DocumentoValidator.isCpfValido("11111111111"));
        assertFalse(DocumentoValidator.isCpfValido("12345678900"));
        assertFalse(DocumentoValidator.isCnpjValido("11222333000182"));
        assertFalse(DocumentoValidator.isValido("123"));
        assertFalse(DocumentoValidator.isValido(null));
    }
}
