package lab.owasp.ai.asistente.modulos.ingesta.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lab.owasp.ai.asistente.comun.dao.RegistroUsoDao;
import lab.owasp.ai.asistente.config.ControlesProperties;
import lab.owasp.ai.asistente.exceptions.NotFoundException;
import lab.owasp.ai.asistente.modulos.ingesta.dao.DocumentoDao;
import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.BorradoResponse;
import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.DocumentoResponse;
import lab.owasp.ai.asistente.modulos.ingesta.service.DocumentoService;

@Service
@RequiredArgsConstructor
public class DocumentoServiceImpl implements DocumentoService {

    private final DocumentoDao documentoDao;
    private final RegistroUsoDao registroUsoDao;
    private final ControlesProperties controles;

    @Override
    public List<DocumentoResponse> listar() {
        return documentoDao.listar();
    }

    @Override
    public BorradoResponse eliminar(String nombre, String usuario) {
        int borrados = documentoDao.eliminar(nombre);
        if (borrados == 0) {
            throw new NotFoundException("no existe el documento '" + nombre + "'");
        }
        if (controles.monitorUse()) {
            registroUsoDao.registrarAccion(usuario, "ELIMINACION", nombre, borrados);
        }
        return new BorradoResponse(nombre, borrados);
    }

    @Override
    public BorradoResponse eliminarTodo(String usuario) {
        int borrados = documentoDao.eliminarTodo();
        if (controles.monitorUse()) {
            registroUsoDao.registrarAccion(usuario, "ELIMINACION", null, borrados);
        }
        return new BorradoResponse(null, borrados);
    }
}
