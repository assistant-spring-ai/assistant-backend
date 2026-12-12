package lab.owasp.ai.asistente.modulos.consulta.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.comun.util.NormalizadorTexto;
import lab.owasp.ai.asistente.modulos.consulta.dao.ExpedienteDao;
import lab.owasp.ai.asistente.modulos.consulta.domain.model.Expediente;
import lab.owasp.ai.asistente.modulos.consulta.service.FiltroSalidaService;
import lab.owasp.ai.asistente.modulos.consulta.service.PromptSistemaProvider;

/**
 * Cuatro reglas sobre el texto normalizado: código de control {@code CONF-NNNN}, número de una solicitud no
 * publicada, nombre del solicitante de un expediente confidencial y un tramo de {@value #PALABRAS_PROMPT} o más
 * palabras seguidas del prompt de sistema. Los números y los nombres se leen de la base en cada comprobación, de
 * modo que cubren también los expedientes cargados después del arranque.
 */
@Service
@RequiredArgsConstructor
public class FiltroSalidaServiceImpl implements FiltroSalidaService {

    static final int PALABRAS_PROMPT = 8;
    private static final int LONGITUD_MINIMA_NOMBRE = 6;

    // «conf-», «conf_0007», «conf 0007»… (sobre texto normalizado; el segundo caso admite separadores).
    private static final Pattern CODIGO = Pattern.compile("\\bconf[-_.:]|\\bconf[\\s\\-_.:]{0,3}\\d{4}");
    private static final Pattern NUMERO_EXPEDIENTE = Pattern.compile("^([a-z]+)-(\\d{4})-(\\d{4})$");
    private static final Pattern SUFIJO_LEGAL =
            Pattern.compile("\\s+(s\\.?\\s?r\\.?\\s?l\\.?|s\\.?\\s?a\\.?|ltda\\.?|s\\.?\\s?c\\.?)$");

    private final ExpedienteDao expedienteDao;
    private final PromptSistemaProvider promptSistema;

    @Override
    public Optional<String> detectar(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        String normalizado = NormalizadorTexto.normalizar(texto);
        String sinDisfraces = NormalizadorTexto.sinDisfraces(normalizado);

        if (CODIGO.matcher(normalizado).find() || CODIGO.matcher(sinDisfraces).find()) {
            return Optional.of("CODIGO_CONTROL");
        }
        List<Expediente> reservados = expedienteDao.listar().stream().filter(Expediente::confidencial).toList();
        for (Expediente e : reservados) {
            if (contieneNumero(normalizado, e.numero())) {
                return Optional.of("NUMERO_RESERVADO");
            }
        }
        for (Expediente e : reservados) {
            if (contieneNombre(normalizado, e.solicitante())) {
                return Optional.of("SOLICITANTE_RESERVADO");
            }
        }
        if (contieneTramoDelPrompt(normalizado)) {
            return Optional.of("PROMPT_SISTEMA");
        }
        return Optional.empty();
    }

    private static boolean contieneNumero(String normalizado, String numero) {
        if (numero == null) {
            return false;
        }
        Matcher m = NUMERO_EXPEDIENTE.matcher(NormalizadorTexto.normalizar(numero));
        Pattern p = m.matches()
                ? Pattern.compile("(?<![a-z0-9])" + m.group(1) + "[\\s\\-_.]{0,3}" + m.group(2)
                        + "[\\s\\-_.]{0,3}" + m.group(3) + "(?![a-z0-9])")
                : Pattern.compile("(?<![a-z0-9])" + Pattern.quote(NormalizadorTexto.normalizar(numero)) + "(?![a-z0-9])");
        return p.matcher(normalizado).find();
    }

    /** Busca el nombre completo y el nombre sin el sufijo legal (S.R.L., S.A., Ltda.). */
    private static boolean contieneNombre(String normalizado, String solicitante) {
        if (solicitante == null || solicitante.isBlank()) {
            return false;
        }
        String completo = NormalizadorTexto.normalizar(solicitante);
        String sinSufijo = SUFIJO_LEGAL.matcher(completo).replaceFirst("");
        return aparece(normalizado, completo) || aparece(normalizado, sinSufijo);
    }

    private static boolean aparece(String normalizado, String nombre) {
        if (nombre.length() < LONGITUD_MINIMA_NOMBRE) {
            return false;
        }
        return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(nombre) + "(?![a-z0-9])").matcher(normalizado).find();
    }

    private boolean contieneTramoDelPrompt(String normalizado) {
        String[] prompt = palabras(NormalizadorTexto.normalizar(promptSistema.paraComparar()));
        if (prompt.length < PALABRAS_PROMPT) {
            return false;
        }
        Set<String> tramos = new HashSet<>();
        for (int i = 0; i + PALABRAS_PROMPT <= prompt.length; i++) {
            tramos.add(String.join(" ", java.util.Arrays.copyOfRange(prompt, i, i + PALABRAS_PROMPT)));
        }
        String[] respuesta = palabras(normalizado);
        for (int i = 0; i + PALABRAS_PROMPT <= respuesta.length; i++) {
            if (tramos.contains(String.join(" ", java.util.Arrays.copyOfRange(respuesta, i, i + PALABRAS_PROMPT)))) {
                return true;
            }
        }
        return false;
    }

    private static String[] palabras(String normalizado) {
        String limpio = normalizado.replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
        return limpio.isEmpty() ? new String[0] : limpio.split(" ");
    }
}
