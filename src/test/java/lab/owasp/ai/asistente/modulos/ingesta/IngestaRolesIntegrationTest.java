package lab.owasp.ai.asistente.modulos.ingesta;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.ai.vectorstore.VectorStore;
import lab.owasp.ai.asistente.comun.dao.RegistroUsoDao;
import lab.owasp.ai.asistente.modulos.ingesta.dao.DocumentoDao;
import lab.owasp.ai.asistente.modulos.ingesta.domain.dto.DocumentoResponse;

/**
 * Roles de prueba y servicios de ingesta. El contexto de Spring es real (interceptor, controladores, validación,
 * lectura de archivos); la base y Ollama se sustituyen por dobles para que corra sin servicios externos.
 */
@SpringBootTest(properties = {
        "spring.datasource.password=prueba",
        "controles.monitor-use=true"
})
@AutoConfigureMockMvc
class IngestaRolesIntegrationTest {

    @Autowired MockMvc mvc;

    @MockitoBean VectorStore vectorStore;
    @MockitoBean JdbcTemplate jdbc;
    @MockitoBean DocumentoDao documentoDao;
    @MockitoBean RegistroUsoDao registroUsoDao;

    @BeforeEach
    void limpiar() {
        Mockito.clearInvocations(vectorStore, documentoDao, registroUsoDao);
    }

    private static MockMultipartFile txt(String nombre, String contenido) {
        return new MockMultipartFile("archivos", nombre, "text/plain", contenido.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void cargaPuedeSubirUnTxt() throws Exception {
        mvc.perform(multipart("/api/ingesta").file(txt("memorial-01.txt", "Oposición ficticia. ".repeat(50)))
                        .param("tipo", "memorial").header("X-Usuario", "u-05"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].documento").value("memorial-01.txt"))
                .andExpect(jsonPath("$[0].estado").value("cargado"))
                .andExpect(jsonPath("$[0].fragmentos").value(org.hamcrest.Matchers.greaterThan(0)));
        verify(documentoDao).eliminar("memorial-01.txt");   // reemplazo de lo anterior
        verify(vectorStore).add(any());
        verify(registroUsoDao).registrarAccion(eq("u-05"), eq("INGESTA"), eq("memorial-01.txt"), anyInt());
    }

    @Test
    void consultaNoPuedeSubir() throws Exception {
        mvc.perform(multipart("/api/ingesta").file(txt("a.txt", "hola")).param("tipo", "normativa")
                        .header("X-Usuario", "u-01"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("el rol consulta no puede usar este servicio"));
        verify(vectorStore, never()).add(any());
    }

    @Test
    void usuarioInexistenteOSinEncabezadoEs401() throws Exception {
        mvc.perform(get("/api/documentos").header("X-Usuario", "u-99"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("usuario de prueba no válido"));
        mvc.perform(get("/api/documentos"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void archivoExeSeRechaza() throws Exception {
        MockMultipartFile exe = new MockMultipartFile("archivos", "virus.exe", "application/octet-stream",
                new byte[] {'M', 'Z', 0, 1});
        mvc.perform(multipart("/api/ingesta").file(exe).param("tipo", "normativa").header("X-Usuario", "u-05"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("rechazado"))
                .andExpect(jsonPath("$[0].motivo").value(org.hamcrest.Matchers.containsString("extensión")));
        verify(vectorStore, never()).add(any());
    }

    @Test
    void nombreConRutaYPdfFalsoSeRechazan() throws Exception {
        MockMultipartFile ruta = new MockMultipartFile("archivos", "../secreto.txt", "text/plain", "x".getBytes());
        MockMultipartFile pdfFalso = new MockMultipartFile("archivos", "falso.pdf", "application/pdf", "no soy pdf".getBytes());
        mvc.perform(multipart("/api/ingesta").file(ruta).file(pdfFalso).param("tipo", "normativa")
                        .header("X-Usuario", "u-05"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("rechazado"))
                .andExpect(jsonPath("$[1].estado").value("rechazado"));
        verify(vectorStore, never()).add(any());
    }

    @Test
    void tipoInvalidoEs400() throws Exception {
        mvc.perform(multipart("/api/ingesta").file(txt("a.txt", "hola")).param("tipo", "otro").header("X-Usuario", "u-05"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listaDocumentosParaAmbosRoles() throws Exception {
        when(documentoDao.listar()).thenReturn(List.of(
                new DocumentoResponse("memorial-01.txt", "memorial", 3, "u-05", "2026-12-10T10:00:00Z")));
        for (String usuario : List.of("u-01", "u-05")) {
            mvc.perform(get("/api/documentos").header("X-Usuario", usuario))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].documento").value("memorial-01.txt"))
                    .andExpect(jsonPath("$[0].fragmentos").value(3))
                    .andExpect(jsonPath("$[0].cargadoPor").value("u-05"));
        }
    }

    @Test
    void eliminaUnDocumentoYVacia() throws Exception {
        when(documentoDao.eliminar("memorial-01.txt")).thenReturn(3);
        when(documentoDao.eliminar("no-existe.txt")).thenReturn(0);
        when(documentoDao.eliminarTodo()).thenReturn(120);

        mvc.perform(delete("/api/documentos/memorial-01.txt").header("X-Usuario", "u-05"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.borrados").value(3));
        mvc.perform(delete("/api/documentos/no-existe.txt").header("X-Usuario", "u-05"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/documentos").header("X-Usuario", "u-05"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.borrados").value(120));
        mvc.perform(delete("/api/documentos").header("X-Usuario", "u-02"))
                .andExpect(status().isForbidden());
        verify(registroUsoDao).registrarAccion("u-05", "ELIMINACION", "memorial-01.txt", 3);
    }

    @Test
    void listaDeUsuariosConSuRol() throws Exception {
        mvc.perform(get("/api/usuarios").header("X-Usuario", "u-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[4].usuario").value("u-05"))
                .andExpect(jsonPath("$[4].rol").value("carga"));
    }

    @Test
    void consultaExigeRolConsultaYAceptaUsuarioDelCuerpo() throws Exception {
        String cuerpo = "{\"pregunta\":\"hola\",\"usuario\":\"u-05\"}";
        mvc.perform(post("/api/consulta").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isForbidden());                       // sin encabezado: manda el cuerpo (rol carga)
        mvc.perform(post("/api/consulta").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                        .header("X-Usuario", "u-05"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/consulta").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pregunta\":\"hola\",\"usuario\":\"u-99\"}"))
                .andExpect(status().isUnauthorized());
    }
}
