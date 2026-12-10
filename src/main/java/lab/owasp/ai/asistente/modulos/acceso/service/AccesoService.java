package lab.owasp.ai.asistente.modulos.acceso.service;

import java.util.List;
import java.util.Set;

import lab.owasp.ai.asistente.modulos.acceso.domain.Rol;
import lab.owasp.ai.asistente.modulos.acceso.domain.UsuarioPrueba;

/**
 * Simulación de roles del laboratorio (no es autenticación): el usuario llega en {@code X-Usuario}
 * y se busca en la lista configurada en {@code laboratorio.usuarios}.
 */
public interface AccesoService {

    /** Rol del usuario. Lanza 401 si el usuario está vacío o no es un usuario de prueba. */
    Rol rolDe(String usuario);

    /** Valida usuario y rol. Lanza 401 si es desconocido y 403 si su rol no está entre los permitidos. */
    Rol autorizar(String usuario, Set<Rol> permitidos);

    /** Usuarios de prueba con su rol. */
    List<UsuarioPrueba> listar();
}
