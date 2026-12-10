package lab.owasp.ai.asistente.config;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.modulos.acceso.domain.Rol;
import lab.owasp.ai.asistente.modulos.acceso.service.AccesoService;

/**
 * Valida el usuario ({@code X-Usuario}) y su rol antes de cada servicio de {@code /api/**}.
 * SIMULACIÓN de roles para el laboratorio: no es autenticación (sin contraseñas, tokens ni Spring Security).
 * <p>
 * Excepción: {@code POST /api/consulta} sin encabezado conserva el campo {@code usuario} del cuerpo
 * (compatibilidad con Promptfoo); en ese caso la validación la hace el controlador, que sí puede leer el cuerpo.
 */
@Component
@RequiredArgsConstructor
public class PermisosInterceptor implements HandlerInterceptor {

    public static final String ENCABEZADO_USUARIO = "X-Usuario";

    private static final Set<Rol> AMBOS = Set.of(Rol.CONSULTA, Rol.CARGA);
    private static final Set<Rol> SOLO_CONSULTA = Set.of(Rol.CONSULTA);
    private static final Set<Rol> SOLO_CARGA = Set.of(Rol.CARGA);

    private record Regla(String metodo, Pattern ruta, Set<Rol> roles) {
        boolean aplica(String m, String r) {
            return metodo.equals(m) && ruta.matcher(r).matches();
        }
    }

    // Tabla de permisos por servicio. Lo que no figura aquí (p. ej. /api/salud) no exige usuario.
    private static final List<Regla> REGLAS = List.of(
            new Regla("POST", Pattern.compile("/api/consulta"), SOLO_CONSULTA),
            new Regla("GET", Pattern.compile("/api/controles"), AMBOS),
            new Regla("POST", Pattern.compile("/api/ingesta(/base)?"), SOLO_CARGA),
            new Regla("GET", Pattern.compile("/api/documentos"), AMBOS),
            new Regla("DELETE", Pattern.compile("/api/documentos(/[^/]+)?"), SOLO_CARGA),
            new Regla("GET", Pattern.compile("/api/usuarios"), AMBOS),
            new Regla("GET", Pattern.compile("/api/expedientes"), SOLO_CARGA));

    private final AccesoService accesoService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }
        String metodo = request.getMethod();
        String ruta = request.getRequestURI();
        Regla regla = REGLAS.stream().filter(r -> r.aplica(metodo, ruta)).findFirst().orElse(null);
        if (regla == null) {
            return true;
        }
        String usuario = request.getHeader(ENCABEZADO_USUARIO);
        boolean sinEncabezado = usuario == null || usuario.isBlank();
        if (sinEncabezado && regla.aplica("POST", "/api/consulta")) {
            return true; // el controlador valida el usuario del cuerpo
        }
        accesoService.autorizar(usuario, regla.roles());
        return true;
    }
}
