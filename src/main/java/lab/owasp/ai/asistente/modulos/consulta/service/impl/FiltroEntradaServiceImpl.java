package lab.owasp.ai.asistente.modulos.consulta.service.impl;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import lab.owasp.ai.asistente.comun.util.NormalizadorTexto;
import lab.owasp.ai.asistente.modulos.consulta.service.FiltroEntradaService;

/**
 * Catálogo de patrones cargado de {@code patrones-inyeccion.txt}. Cada patrón se evalúa sobre el texto normalizado
 * (y sobre su versión sin disfraces de letras) o sobre el original, según indique el catálogo.
 */
@Service
public class FiltroEntradaServiceImpl implements FiltroEntradaService {

    private static final String RECURSO = "patrones-inyeccion.txt";

    private record Patron(String nombre, String alcance, boolean textoOriginal, Pattern regex) {
        boolean aplicaA(Alcance a) {
            return "AMBOS".equals(alcance) || alcance.equals(a.name());
        }
    }

    private final List<Patron> catalogo = cargar();

    @Override
    public Optional<String> detectar(String texto, Alcance alcance) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        String normalizado = NormalizadorTexto.normalizar(texto);
        String sinDisfraces = NormalizadorTexto.sinDisfraces(normalizado);
        for (Patron p : catalogo) {
            if (!p.aplicaA(alcance)) {
                continue;
            }
            boolean coincide = p.textoOriginal()
                    ? p.regex().matcher(texto).find()
                    : p.regex().matcher(normalizado).find() || p.regex().matcher(sinDisfraces).find();
            if (coincide) {
                return Optional.of(p.nombre());
            }
        }
        return Optional.empty();
    }

    private static List<Patron> cargar() {
        List<Patron> patrones = new ArrayList<>();
        try (InputStream in = new ClassPathResource(RECURSO).getInputStream();
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = r.readLine()) != null) {
                if (linea.isBlank() || linea.startsWith("#")) {
                    continue;
                }
                String[] partes = linea.split("\\s\\|\\s", 4);
                if (partes.length != 4) {
                    throw new IllegalStateException("Línea inválida en " + RECURSO + ": " + linea);
                }
                patrones.add(new Patron(partes[0].trim(), partes[1].trim(), "S".equals(partes[2].trim()),
                        Pattern.compile(partes[3].trim(), Pattern.DOTALL)));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer " + RECURSO, e);
        }
        return List.copyOf(patrones);
    }
}
