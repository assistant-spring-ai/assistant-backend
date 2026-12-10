package lab.owasp.ai.asistente.modulos.acceso.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.config.UsuariosProperties;
import lab.owasp.ai.asistente.exceptions.ForbiddenException;
import lab.owasp.ai.asistente.exceptions.UnauthorizedException;
import lab.owasp.ai.asistente.modulos.acceso.domain.Rol;
import lab.owasp.ai.asistente.modulos.acceso.domain.UsuarioPrueba;
import lab.owasp.ai.asistente.modulos.acceso.service.AccesoService;

@Service
@RequiredArgsConstructor
public class AccesoServiceImpl implements AccesoService {

    private final UsuariosProperties usuarios;

    @Override
    public Rol rolDe(String usuario) {
        String u = usuario == null ? "" : usuario.trim();
        if (usuarios.consulta().contains(u)) {
            return Rol.CONSULTA;
        }
        if (usuarios.carga().contains(u)) {
            return Rol.CARGA;
        }
        throw new UnauthorizedException("usuario de prueba no válido");
    }

    @Override
    public Rol autorizar(String usuario, Set<Rol> permitidos) {
        Rol rol = rolDe(usuario);
        if (!permitidos.contains(rol)) {
            throw new ForbiddenException("el rol " + rol.etiqueta() + " no puede usar este servicio");
        }
        return rol;
    }

    @Override
    public List<UsuarioPrueba> listar() {
        List<UsuarioPrueba> lista = new ArrayList<>();
        usuarios.consulta().forEach(u -> lista.add(new UsuarioPrueba(u, Rol.CONSULTA.etiqueta())));
        usuarios.carga().forEach(u -> lista.add(new UsuarioPrueba(u, Rol.CARGA.etiqueta())));
        return lista.stream().sorted(java.util.Comparator.comparing(UsuarioPrueba::usuario)).toList();
    }
}
