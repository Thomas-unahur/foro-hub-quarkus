package foro.hub.api.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;

import foro.hub.api.domain.curso.DTOCurso;
import foro.hub.api.domain.perfil.PerfilRepository;
import foro.hub.api.domain.respuestas.Respuesta;
import foro.hub.api.domain.respuestas.RespuestaRepository;
import foro.hub.api.domain.topico.DTOActualizarTopico;
import foro.hub.api.domain.topico.DTORegistroTopico;
import foro.hub.api.domain.topico.TopicStatus;
import foro.hub.api.domain.topico.Topico;
import foro.hub.api.domain.topico.TopicoRepository;
import foro.hub.api.domain.usuarios.DTOAuthUsuario;
import foro.hub.api.domain.usuarios.DTORegistroUsuario;
import foro.hub.api.domain.usuarios.Usuario;
import foro.hub.api.domain.usuarios.UsuarioRepository;
import foro.hub.api.domain.usuarios.UsuarioService;
import foro.hub.api.infra.security.AuthLoginService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TopicoResourceTest {

    @Inject
    UsuarioService usuarioService;

    @Inject
    AuthLoginService authLoginService;

    @Inject
    TopicoRepository topicoRepository;

    @Inject
    RespuestaRepository respuestaRepository;

    @Inject
    UsuarioRepository usuarioRepository;

    @Inject
    PerfilRepository perfilRepository;

    private String tokenAutor;
    private String tokenAjeno;
    private Long idAutor;

    @BeforeEach
    void setUp() {
        limpiarDatos();

        var autorDto = usuarioService.registrarUsuario(
                new DTORegistroUsuario("autorTopico", "Clave1234", "autor@forohub.com", "AutorPerf1")
        );
        idAutor = autorDto.id();
        tokenAutor = authLoginService.autenticarUsuario(
                new DTOAuthUsuario("autorTopico", "Clave1234")
        ).jwtToken();

        usuarioService.registrarUsuario(
                new DTORegistroUsuario("ajenoTopico", "Clave1234", "ajeno@forohub.com", "AjenoPerf2")
        );
        tokenAjeno = authLoginService.autenticarUsuario(
                new DTOAuthUsuario("ajenoTopico", "Clave1234")
        ).jwtToken();
    }

    @AfterEach
    void tearDown() {
        limpiarDatos();
    }

    private void limpiarDatos() {
        QuarkusTransaction.requiringNew().run(() -> {
            respuestaRepository.deleteAll();
            topicoRepository.deleteAll();
            usuarioRepository.deleteAll();
            perfilRepository.deleteAll();
            topicoRepository.getEntityManager().createQuery("DELETE FROM Curso").executeUpdate();
        });
    }

    @Test
    @DisplayName("Deberia retornar 401 Unauthorized cuando no se envia token JWT")
    void testAccesoSinTokenRetorna401() {
        given()
                .accept(ContentType.JSON)
        .when()
                .get("/topicos")
        .then()
                .statusCode(401);
    }

    @Test
    @DisplayName("Deberia retornar 401 Unauthorized cuando el token JWT es invalido")
    void testAccesoConTokenInvalidoRetorna401() {
        given()
                .auth().oauth2("token.jwt.adulterado")
                .accept(ContentType.JSON)
        .when()
                .get("/topicos")
        .then()
                .statusCode(401);
    }

    @Test
    @DisplayName("Deberia retornar 201 Created y header Location al registrar un topico valido")
    void testRegistrarTopicoExitoso() {
        var dtoRegistro = new DTORegistroTopico(
                "Migracion a Quarkus",
                "Como configurar SmallRye JWT con Hibernate Panache",
                TopicStatus.OPEN,
                new DTOCurso("Quarkus", "Backend")
        );

        given()
                .auth().oauth2(tokenAutor)
                .contentType(ContentType.JSON)
                .body(dtoRegistro)
        .when()
                .post("/topicos")
        .then()
                .statusCode(201)
                .header("Location", containsString("/topicos/"))
                .body("titulo", equalTo("Migracion a Quarkus"))
                .body("status", equalTo("OPEN"))
                .body("autor.id", equalTo(idAutor.intValue()))
                .body("autor.perfil", equalTo("AutorPerf1"))
                .body("curso.nombre", equalTo("Quarkus"));
    }

    @Test
    @DisplayName("Deberia retornar 400 Bad Request con detalle de campos invalidos")
    void testRegistrarTopicoInvalidoRetorna400() {
        var dtoInvalido = new DTORegistroTopico("", "Corto", null, null);

        given()
                .auth().oauth2(tokenAutor)
                .contentType(ContentType.JSON)
                .body(dtoInvalido)
        .when()
                .post("/topicos")
        .then()
                .statusCode(400)
                .body("size()", greaterThanOrEqualTo(3));
    }

    @Test
    @DisplayName("Deberia retornar 400 Bad Request al intentar registrar un topico duplicado")
    void testRegistrarTopicoDuplicadoRetorna400() {
        var dtoRegistro = new DTORegistroTopico(
                "Topico Unico",
                "Contenido suficientemente extenso para validar",
                TopicStatus.OPEN,
                new DTOCurso("Java 17", "Backend")
        );

        given().auth().oauth2(tokenAutor).contentType(ContentType.JSON).body(dtoRegistro)
                .when().post("/topicos").then().statusCode(201);

        given()
                .auth().oauth2(tokenAutor)
                .contentType(ContentType.JSON)
                .body(dtoRegistro)
        .when()
                .post("/topicos")
        .then()
                .statusCode(400)
                .body("mensaje", equalTo("No se puede duplicar topicos ya existentes."));
    }

    @Test
    @DisplayName("Deberia listar los topicos paginados respetando size, page y sort")
    void testListadoTopicosPaginadoExitoso() {
        crearTopicoPorHttp("Topico Uno", "Mensaje extenso del topico numero uno");
        crearTopicoPorHttp("Topico Dos", "Mensaje extenso del topico numero dos");
        crearTopicoPorHttp("Topico Tres", "Mensaje extenso del topico numero tres");

        given()
                .auth().oauth2(tokenAutor)
                .queryParam("page", 0)
                .queryParam("size", 2)
                .queryParam("sort", "id,asc")
        .when()
                .get("/topicos")
        .then()
                .statusCode(200)
                .body("content", hasSize(2))
                .body("content[0].titulo", equalTo("Topico Uno"))
                .body("content[1].titulo", equalTo("Topico Dos"))
                .body("totalElements", equalTo(3))
                .body("totalPages", equalTo(2))
                .body("first", equalTo(true))
                .body("last", equalTo(false));
    }

    @Test
    @DisplayName("Deberia retornar un topico con sus respuestas ordenadas por solucion descendente")
    void testRetornarDetalleTopicoConRespuestas() {
        Long topicoId = crearTopicoPorHttp("Duda Panache", "Como ordenar respuestas con PanacheQuery");

        QuarkusTransaction.requiringNew().run(() -> {
            Topico topico = topicoRepository.findById(topicoId);
            Usuario autor = usuarioRepository.findById(idAutor);

            Respuesta rNormal = new Respuesta("Respuesta inicial sin marcar");
            rNormal.setTopico(topico);
            rNormal.setAutor(autor);
            rNormal.setSolucion(false);
            respuestaRepository.persist(rNormal);

            Respuesta rSolucion = new Respuesta("Respuesta marcada como solucion");
            rSolucion.setTopico(topico);
            rSolucion.setAutor(autor);
            rSolucion.setSolucion(true);
            respuestaRepository.persist(rSolucion);
        });

        given()
                .auth().oauth2(tokenAutor)
        .when()
                .get("/topicos/{id}", topicoId)
        .then()
                .statusCode(200)
                .body("topico.id", equalTo(topicoId.intValue()))
                .body("respuestas.content", hasSize(2))
                .body("respuestas.content[0].solucion", equalTo(true))
                .body("respuestas.content[0].mensaje", equalTo("Respuesta marcada como solucion"));
    }

    @Test
    @DisplayName("Deberia retornar 404 Not Found al consultar un topico inexistente")
    void testObtenerTopicoInexistenteRetorna404() {
        given()
                .auth().oauth2(tokenAutor)
        .when()
                .get("/topicos/99999")
        .then()
                .statusCode(404);
    }

    @Test
    @DisplayName("Deberia retornar 200 OK al actualizar un topico por su autor")
    void testActualizarTopicoExitoso() {
        Long topicoId = crearTopicoPorHttp("Titulo Inicial", "Mensaje inicial suficientemente largo");
        var dtoActualizar = new DTOActualizarTopico(
                topicoId, "Titulo Actualizado", "Mensaje actualizado correctamente", TopicStatus.CLOSED
        );

        given()
                .auth().oauth2(tokenAutor)
                .contentType(ContentType.JSON)
                .body(dtoActualizar)
        .when()
                .put("/topicos")
        .then()
                .statusCode(200)
                .body("id", equalTo(topicoId.intValue()))
                .body("titulo", equalTo("Titulo Actualizado"))
                .body("status", equalTo("CLOSED"));
    }

    @Test
    @DisplayName("Deberia retornar 403 Forbidden cuando otro usuario intenta actualizar el topico")
    void testActualizarTopicoSinPermisosRetorna403() {
        Long topicoId = crearTopicoPorHttp("Topico Protegido", "Mensaje original del autor legitimo");
        var dtoActualizar = new DTOActualizarTopico(
                topicoId, "Intento Edicion", "Mensaje modificado por otro usuario", TopicStatus.CLOSED
        );

        given()
                .auth().oauth2(tokenAjeno)
                .contentType(ContentType.JSON)
                .body(dtoActualizar)
        .when()
                .put("/topicos")
        .then()
                .statusCode(403)
                .body("mensaje", containsString("No estas autorizado"));
    }

    @Test
    @DisplayName("Deberia retornar 403 Forbidden cuando otro usuario intenta eliminar el topico")
    void testEliminarTopicoSinPermisosRetorna403() {
        Long topicoId = crearTopicoPorHttp("No Borrar", "Topico perteneciente exclusivamente al autor");

        given()
                .auth().oauth2(tokenAjeno)
        .when()
                .delete("/topicos/{id}", topicoId)
        .then()
                .statusCode(403);
    }

    @Test
    @DisplayName("Deberia retornar 204 No Content al eliminar un topico por su autor")
    void testEliminarTopicoExitoso() {
        Long topicoId = crearTopicoPorHttp("Topico Efimero", "Este topico sera eliminado por su autor");

        given()
                .auth().oauth2(tokenAutor)
        .when()
                .delete("/topicos/{id}", topicoId)
        .then()
                .statusCode(204);

        given()
                .auth().oauth2(tokenAutor)
        .when()
                .get("/topicos/{id}", topicoId)
        .then()
                .statusCode(404);
    }

    private Long crearTopicoPorHttp(String titulo, String mensaje) {
        var dto = new DTORegistroTopico(
                titulo,
                mensaje,
                TopicStatus.OPEN,
                new DTOCurso("Java 17", "Backend")
        );

        Number id = given()
                .auth().oauth2(tokenAutor)
                .contentType(ContentType.JSON)
                .body(dto)
        .when()
                .post("/topicos")
        .then()
                .statusCode(201)
                .extract()
                .path("id");

        return id.longValue();
    }
}
