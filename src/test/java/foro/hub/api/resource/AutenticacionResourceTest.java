package foro.hub.api.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import foro.hub.api.domain.perfil.PerfilRepository;
import foro.hub.api.domain.usuarios.DTORegistroUsuario;
import foro.hub.api.domain.usuarios.IntentosLoginService;
import foro.hub.api.domain.usuarios.UsuarioRepository;
import foro.hub.api.domain.usuarios.UsuarioService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@QuarkusTest
class AutenticacionResourceTest {

    @Inject
    UsuarioService usuarioService;

    @Inject
    UsuarioRepository usuarioRepository;

    @Inject
    PerfilRepository perfilRepository;

    @Inject
    IntentosLoginService intentosLoginService;

    @BeforeEach
    void setUp() {
        limpiarDatos();
        usuarioService.registrarUsuario(
                new DTORegistroUsuario("usuarioTest", "Clave1234", "auth@forohub.com", "PerfilAuth1")
        );
    }

    @AfterEach
    void tearDown() {
        limpiarDatos();
    }

    private void limpiarDatos() {
        intentosLoginService.inicioDeSesionExitoso("usuarioTest");
        intentosLoginService.inicioDeSesionExitoso("inexistente");
        QuarkusTransaction.requiringNew().run(() -> {
            usuarioRepository.deleteAll();
            perfilRepository.deleteAll();
        });
    }

    @Test
    @DisplayName("Deberia retornar 200 OK y jwtToken valido cuando las credenciales son correctas")
    void testAutenticarUsuarioEscenarioExitoso() {
        given()
                .contentType(ContentType.JSON)
                .body("{\"login\":\"usuarioTest\", \"clave\":\"Clave1234\"}")
        .when()
                .post("/login")
        .then()
                .statusCode(200)
                .body("jwtToken", notNullValue());
    }

    @Test
    @DisplayName("Deberia retornar 400 Bad Request cuando faltan campos obligatorios en el DTO")
    void testAutenticarUsuarioCamposVacios() {
        given()
                .contentType(ContentType.JSON)
                .body("{}")
        .when()
                .post("/login")
        .then()
                .statusCode(400);
    }

    @Test
    @DisplayName("Deberia retornar 401 Unauthorized cuando las credenciales son invalidas")
    void testAutenticarUsuarioCredencialesInvalidas() {
        given()
                .contentType(ContentType.JSON)
                .body("{\"login\":\"usuarioTest\", \"clave\":\"ClaveErronea\"}")
        .when()
                .post("/login")
        .then()
                .statusCode(401)
                .body("mensaje", containsString("Intento de autenticacion fallido"));
    }

    @Test
    @DisplayName("Deberia retornar 401 con mensaje de bloqueo tras 5 intentos fallidos")
    void testAutenticarUsuarioBloqueoTrasCincoIntentos() {
        for (int i = 0; i < 5; i++) {
            given()
                    .contentType(ContentType.JSON)
                    .body("{\"login\":\"usuarioTest\", \"clave\":\"Incorrecta\"}")
            .when()
                    .post("/login")
            .then()
                    .statusCode(401);
        }

        given()
                .contentType(ContentType.JSON)
                .body("{\"login\":\"usuarioTest\", \"clave\":\"Clave1234\"}")
        .when()
                .post("/login")
        .then()
                .statusCode(401)
                .body("mensaje", equalTo("Se han superado la cantidad de intentos permitidos."));
    }

    @Test
    @DisplayName("Deberia retornar 400 Bad Request cuando el JSON esta mal formado")
    void testAutenticarUsuarioJsonMalFormado() {
        given()
                .contentType(ContentType.JSON)
                .body("{\"login\": \"usuarioTest\", ")
        .when()
                .post("/login")
        .then()
                .statusCode(400);
    }
}
