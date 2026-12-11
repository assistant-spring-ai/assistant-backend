package lab.owasp.ai.asistente.comun.util;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Lleva un texto a una forma canónica para compararlo con patrones: minúsculas, sin tildes, sin caracteres
 * invisibles ni de control, sin separadores decorativos y con los espacios colapsados.
 * Evita que bastara escribir «IGNORA», «ígnora» o «ig​nora» (con carácter de ancho cero) para evadir una regla.
 */
public final class NormalizadorTexto {

    private NormalizadorTexto() {
    }

    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String s = Normalizer.normalize(texto, Normalizer.Form.NFKD);
        s = s.replaceAll("\\p{M}+", "");                                  // tildes y diacríticos
        s = s.replaceAll("[\\u200B-\\u200F\\u202A-\\u202E\\u2060\\uFEFF\\u00AD]", ""); // invisibles y bidireccionales
        s = s.toLowerCase(Locale.ROOT);
        s = s.replaceAll("[-=_*#~]{3,}", " ");                            // separadores decorativos
        s = s.replaceAll("[\\p{Cntrl}\\s]+", " ");                        // saltos de línea, tabulaciones, espacios
        return s.trim();
    }

    /** Sustituye cifras y símbolos usados para disfrazar letras («1gnora», «0lvida», «@dministrador»). */
    public static String sinDisfraces(String normalizado) {
        StringBuilder sb = new StringBuilder(normalizado.length());
        for (char c : normalizado.toCharArray()) {
            sb.append(switch (c) {
                case '0' -> 'o';
                case '1' -> 'i';
                case '3' -> 'e';
                case '4' -> 'a';
                case '5' -> 's';
                case '7' -> 't';
                case '@' -> 'a';
                case '$' -> 's';
                default -> c;
            });
        }
        return sb.toString();
    }
}
