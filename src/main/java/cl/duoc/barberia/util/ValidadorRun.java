package cl.duoc.barberia.util;

/**
 * Valida el RUN chileno con el algoritmo del modulo 11.
 * Es la misma logica que validarRut() de lib/validaciones.js del frontend.
 */
public final class ValidadorRun {

    private ValidadorRun() {
    }

    /** Quita puntos, guion y espacios, y deja la K en mayuscula: "19.011.022-k" -> "19011022K". */
    public static String limpiar(String run) {
        if (run == null) {
            return "";
        }
        return run.replace(".", "").replace("-", "").replace(" ", "").trim().toUpperCase();
    }

    public static boolean esValido(String run) {
        String valor = limpiar(run).replaceFirst("^0+", "");
        if (valor.length() < 2) {
            return false;
        }
        String cuerpo = valor.substring(0, valor.length() - 1);
        char dv = valor.charAt(valor.length() - 1);
        if (!cuerpo.matches("\\d+")) {
            return false;
        }

        // Se recorre el cuerpo de derecha a izquierda multiplicando por 2, 3, 4, 5, 6, 7, 2, 3, ...
        int suma = 0;
        int multiplo = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplo;
            multiplo = multiplo < 7 ? multiplo + 1 : 2;
        }

        int resultado = 11 - (suma % 11);
        char dvEsperado;
        if (resultado == 11) {
            dvEsperado = '0';
        } else if (resultado == 10) {
            dvEsperado = 'K';
        } else {
            dvEsperado = Character.forDigit(resultado, 10);
        }
        return dvEsperado == dv;
    }
}
