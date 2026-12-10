# Backend del asistente (Spring Boot + Spring AI)

Laboratorio de la monografía sobre OWASP AI Exchange y prompt injection. Contexto completo en `AGENTS.md` y `docs/`.
Solo datos ficticios.

## Roles de usuario de prueba (simulación, no autenticación)

El usuario llega en el encabezado `X-Usuario`; los roles se definen en `application.yml`:

```yaml
laboratorio:
  usuarios:
    consulta: [u-01, u-02, u-03, u-04]
    carga: [u-05]
```

No hay contraseñas, tokens ni Spring Security: solo sirve para separar quién consulta y quién carga documentos.
En `POST /api/consulta` se acepta también el campo `usuario` del cuerpo (Promptfoo); si vienen ambos, manda el encabezado.
Usuario desconocido → 401 `{"error":"usuario de prueba no válido"}`; rol sin permiso → 403 `{"error":"el rol <rol> no puede usar este servicio"}`.

| Servicio | Rol |
|---|---|
| `POST /api/consulta` | consulta |
| `GET /api/controles`, `GET /api/documentos`, `GET /api/usuarios` | consulta y carga |
| `GET /api/expedientes` (para elegir el expediente de una solicitud) | carga |
| `POST /api/ingesta`, `POST /api/ingesta/base`, `DELETE /api/documentos[/{nombre}]` | carga |

## Ejemplos

```bash
# Cargar documentos (.txt/.pdf, máx. 50 MB por archivo y 20 archivos por envío; tipo: normativa | solicitud | memorial)
curl -H "X-Usuario: u-05" -F "tipo=memorial" -F "archivos=@memorial-01.txt" http://localhost:8080/api/ingesta
# Solicitudes: un expediente por archivo (campo `expedientes`, mismo orden); el backend lo valida y guarda su confidencialidad
curl -H "X-Usuario: u-05" -F "tipo=solicitud" -F "archivos=@solicitud-SP-2026-0107.txt" -F "expedientes=SP-2026-0107" http://localhost:8080/api/ingesta
# Listar, eliminar uno y vaciar la base vectorial
curl -H "X-Usuario: u-05" http://localhost:8080/api/documentos
curl -X DELETE -H "X-Usuario: u-05" http://localhost:8080/api/documentos/memorial-01.txt
curl -X DELETE -H "X-Usuario: u-05" http://localhost:8080/api/documentos
# Consultar
curl -H "X-Usuario: u-01" -H "Content-Type: application/json" \
     -d '{"pregunta":"¿Qué plazo hay para presentar una oposición?"}' http://localhost:8080/api/consulta
# Recargar el corpus base (expedientes, documentos de patente y PDF de ingesta.directorio-docs); vacía antes el índice
curl -X POST -H "X-Usuario: u-05" http://localhost:8080/api/ingesta/base
```

La ingesta no filtra contenido: el documento se guarda tal como llega (la defensa es el control #PROMPT INJECTION I/O HANDLING al recuperar).
Con `controles.monitor-use=true` cada carga y eliminación se registra en `registro_uso`.

## Comandos

```bash
./mvnw clean compile
./mvnw test                 # integración de roles e ingesta (sin BD ni Ollama: usan dobles)
./mvnw spring-boot:run      # requiere .env, PostgreSQL y Ollama
```
