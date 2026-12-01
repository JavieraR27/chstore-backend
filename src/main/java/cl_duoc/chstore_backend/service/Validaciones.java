package cl_duoc.chstore_backend.service;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import cl_duoc.chstore_backend.exception.ErrorNegocio;

/**
 * Reglas de validación compartidas. Son las mismas que aplica el frontend
 * (utils/validaciones.js), así el servidor no depende de que el navegador las haya revisado.
 */
public final class Validaciones {

    public static final List<String> DOMINIOS_PERMITIDOS = List.of("@duoc.cl", "@profesor.duoc.cl", "@gmail.com");
    private static final Pattern FORMATO_CORREO = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern FORMATO_RUN = Pattern.compile("^[0-9]+[0-9K]$");

    private Validaciones() {
    }

    /** Devuelve el texto sin espacios a los lados, o lanza 400 si viene vacío. */
    public static String requerido(String valor, String campo, String nombreVisible) {
        if (valor == null || valor.isBlank()) {
            throw ErrorNegocio.invalido("El campo " + nombreVisible + " es obligatorio.", campo);
        }
        return valor.trim();
    }

    public static <T> T requerido(T valor, String campo, String nombreVisible) {
        if (valor == null) throw ErrorNegocio.invalido("El campo " + nombreVisible + " es obligatorio.", campo);
        return valor;
    }

    /** RUN chileno sin puntos ni guion, con dígito verificador correcto. Devuelve el RUN normalizado. */
    public static String run(String valor) {
        String run = requerido(valor, "run", "RUN").toUpperCase(Locale.ROOT);
        if (run.contains(".") || run.contains("-")) {
            throw ErrorNegocio.invalido("El RUN debe ingresarse sin puntos ni guion. Ej: 19011029K", "run");
        }
        if (run.length() < 7 || run.length() > 9) {
            throw ErrorNegocio.invalido("El RUN debe tener entre 7 y 9 caracteres.", "run");
        }
        if (!FORMATO_RUN.matcher(run).matches()) {
            throw ErrorNegocio.invalido("El RUN solo puede contener números y, opcionalmente, la letra K al final.", "run");
        }
        String cuerpo = run.substring(0, run.length() - 1);
        if (run.charAt(run.length() - 1) != digitoVerificador(cuerpo)) {
            throw ErrorNegocio.invalido("El RUN ingresado no es válido. Verifica el dígito verificador.", "run");
        }
        return run;
    }

    /** Algoritmo módulo 11. */
    static char digitoVerificador(String cuerpo) {
        int suma = 0;
        int factor = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += (cuerpo.charAt(i) - '0') * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int resto = 11 - (suma % 11);
        if (resto == 11) return '0';
        if (resto == 10) return 'K';
        return (char) ('0' + resto);
    }

    /** Correo con formato válido y de un dominio permitido. Devuelve el correo en minúsculas. */
    public static String correo(String valor) {
        String correo = requerido(valor, "correo", "correo").toLowerCase(Locale.ROOT);
        if (correo.length() > 100) throw ErrorNegocio.invalido("El correo no puede superar los 100 caracteres.", "correo");
        if (!FORMATO_CORREO.matcher(correo).matches()) {
            throw ErrorNegocio.invalido("El formato del correo no es válido.", "correo");
        }
        if (DOMINIOS_PERMITIDOS.stream().noneMatch(correo::endsWith)) {
            throw ErrorNegocio.invalido("Solo se aceptan correos @duoc.cl, @profesor.duoc.cl y @gmail.com.", "correo");
        }
        return correo;
    }

    /** Correo opcional (checkout de invitado): si viene, debe tener formato válido. */
    public static String correoOpcional(String valor) {
        if (valor == null || valor.isBlank()) return null;
        String correo = valor.trim().toLowerCase(Locale.ROOT);
        if (!FORMATO_CORREO.matcher(correo).matches()) {
            throw ErrorNegocio.invalido("El formato del correo no es válido.", "correo");
        }
        return correo;
    }

    public static String password(String valor) {
        if (valor == null || valor.length() < 4 || valor.length() > 64) {
            throw ErrorNegocio.invalido("La contraseña debe tener entre 4 y 64 caracteres.", "password");
        }
        return valor;
    }

    /** Texto opcional: null o vacío quedan como null; si no, sin espacios a los lados. */
    public static String opcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
