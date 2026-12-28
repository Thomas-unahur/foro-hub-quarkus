package foro.hub.api.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

import foro.hub.api.domain.perfil.PerfilRepository;
import foro.hub.api.domain.usuarios.DTORegistroUsuario;
import foro.hub.api.domain.usuarios.UsuarioRepository;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@QuarkusTest
class UsuarioResourceTest {

    @Inject
    UsuarioRepository usuarioRepository;

    @Inject
    PerfilRepository perfilRepository;

    @BeforeEach
    void setUp() {
        limpiarDatos();
    }

    @AfterEach
    void tearDown() {
        limpiarDatos();
    }

    private void limpiarDatos() {
        QuarkusTransaction.requiringNew().run(() -> {
            usuarioRepository.deleteAll();
            perfilRepository.deleteAll();
        });
    }

    @Test
    @DisplayName("Deberia registrar usuario correctamente y retornar 201 Created con header Location")
    void registrarUsuarioExito() {
        DTORegistroUsuario dtoRegistro = new DTORegistroUsuario(
                "usuarioTest", "Clave1234", "test@email.com", "Usuario123"
        );

        Integer idCreado = given()
                .contentType(ContentType.JSON)
                .body(dtoRegistro)
        .when()
                .post("/usuarios")
        .then()
                .statusCode(201)
                .header("Location", containsString("/usuarios/"))
                .body("login", equalTo("usuarioTest"))
                .body("email", equalTo("test@email.com"))
                .extract()
                .path("id");

        org.junit.jupiter.api.Assertions.assertNotNull(idCreado);
    }

    @Test
    @DisplayName("Deberia retornar 400 Bad Request cuando los datos de registro son invalidos")
    void registrarUsuarioBadRequest() {
        DTORegistroUsuario dtoInvalido = new DTORegistroUsuario("", "", "emailInvalido", "");

        given()
                .contentType(ContentType.JSON)
                .body(dtoInvalido)
        .when()
                .post("/usuarios")
        .then()
                .statusCode(400);
    }

    @Test
    @DisplayName("Deberia retornar 400 Bad Request al intentar duplicar login existente")
    void registrarUsuarioDuplicado() {
        DTORegistroUsuario primero = new DTORegistroUsuario(
                "usuarioTest", "Clave1234", "uno@email.com", "PerfilUno1"
        );
        DTORegistroUsuario duplicado = new DTORegistroUsuario(
                "usuarioTest", "Clave1234", "dos@email.com", "PerfilDos2"
        );

        given().contentType(ContentType.JSON).body(primero).when().post("/usuarios").then().statusCode(201);

        given()
                .contentType(ContentType.JSON)
                .body(duplicado)
        .when()
                .post("/usuarios")
        .then()
                .statusCode(400)
                .body("mensaje", equalTo("El usuario ingresado ya existe"));
    }
}
