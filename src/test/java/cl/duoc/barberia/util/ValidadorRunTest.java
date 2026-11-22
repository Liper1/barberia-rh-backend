package cl.duoc.barberia.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ValidadorRunTest {

    @ParameterizedTest
    @ValueSource(strings = {"1901102K", "123456785", "111111111", "177777773", "19.011.02-k", "12.345.678-5"})
    void aceptaRunValidos(String run) {
        assertTrue(ValidadorRun.esValido(run));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"123456789", "19011020", "abc", "K", "12A456785"})
    void rechazaRunInvalidos(String run) {
        assertFalse(ValidadorRun.esValido(run));
    }

    @Test
    void limpiarQuitaPuntosGuionYPoneKMayuscula() {
        assertEquals("1901102K", ValidadorRun.limpiar("1.901.102-k"));
    }
}
