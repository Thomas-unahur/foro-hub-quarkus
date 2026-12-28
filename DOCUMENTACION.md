# Documentación Técnica y Guía de Arquitectura — Foro-Hub Quarkus

Este documento describe la arquitectura interna del sistema, el modelo relacional, el flujo criptográfico de autenticación con **SmallRye JWT**, el tratamiento centralizado de errores y las decisiones técnicas aplicadas durante la migración desde Spring Boot 3 a **Quarkus 3.15 (Java 17)**.

---

## 1. Arquitectura del Sistema

El proyecto sigue una arquitectura en capas gobernada por **Jakarta CDI (Quarkus ArC)**, donde el cableado de dependencias, el registro de mapeadores de excepciones y la generación de proxies transaccionales se resuelven en tiempo de compilación (*build-time augmentation*).

```mermaid
flowchart TD
    Client["Cliente HTTP (JSON + Bearer JWT)"]
    subgraph QuarkusRuntime["Quarkus Runtime (Vert.x + Quarkus REST)"]
        JWTLayer["SmallRye JWT Auth Mechanism (Verificación RS256 + @RolesAllowed / @PermitAll)"]
        Resources["Recursos REST: AutenticacionResource, UsuarioResource, TopicoResource"]
        ErrMapper["TratadorDeErrores (@ServerExceptionMapper)"]
    end
    subgraph DomainLayer["Capa de Dominio y Servicios CDI (@ApplicationScoped)"]
        UserProv["AuthenticatedUserProvider (JsonWebToken -> Usuario)"]
        Services["AuthLoginService, IntentosLoginService, UsuarioService, TopicoService"]
        Validators["Instance<ValidadorDeDuplicados> -> TopicosNoDuplicados"]
        TokenSvc["TokenService (SmallRye Jwt Builder + JWTParser)"]
    end
    subgraph PersistenceLayer["Capa de Persistencia (Hibernate ORM + Panache + Flyway)"]
        Repos["PanacheRepository: TopicoRepository, UsuarioRepository, PerfilRepository, RespuestaRepository"]
        DB[("MySQL 8 (Prod) / H2 MODE=MySQL (%test)")]
    end

    Client --> JWTLayer
    JWTLayer --> Resources
    Resources --> UserProv
    Resources --> Services
    Services --> Validators
    Services --> TokenSvc
    Services --> Repos
    Validators --> Repos
    UserProv --> Repos
    Repos --> DB
    Resources -. "Excepciones" .-> ErrMapper
    Services -. "Excepciones" .-> ErrMapper
```

### Estructura de paquetes

```text
src/main/java/foro/hub/api/
├── controller/
│   ├── AutenticacionResource.java      # POST /login (@PermitAll)
│   ├── TopicoResource.java             # CRUD /topicos (@RolesAllowed("USER"))
│   └── UsuarioResource.java            # POST /usuarios (@PermitAll)
├── domain/
│   ├── curso/                          # Entidad Curso y DTOCurso
│   ├── perfil/                         # Entidad Perfil y PerfilRepository
│   ├── respuestas/                     # Entidad Respuesta, RespuestaRepository y DTO
│   ├── topico/                         # Entidad Topico, TopicStatus, TopicoRepository, TopicoService y DTOs
│   │   └── validaciones/               # Interfaz ValidadorDeDuplicados y TopicosNoDuplicados
│   └── usuarios/                       # Entidad Usuario, UsuarioRepository, UsuarioService, IntentosLoginService y DTOs
└── infra/
    ├── errores/                        # Excepciones de dominio y TratadorDeErrores (@ServerExceptionMapper)
    ├── paginacion/                     # PageResponse<T> y PaginacionRequest con whitelist de ordenamiento
    └── security/                       # TokenService, AuthLoginService, AuthenticatedUserProvider, DTOJWTToken
```

---

## 2. Matriz Técnica de Migración (Spring Boot 3 → Quarkus 3.15)

Se prescindió deliberadamente de extensiones de compatibilidad (`quarkus-spring-web`, `quarkus-spring-data-jpa`, `quarkus-spring-security`, `quarkus-spring-di`) para adoptar los estándares Jakarta EE 10 y MicroProfile:

| Componente / Responsabilidad | Implementación Original (Spring Boot 3) | Implementación Migrada (Quarkus 3.15) | Justificación Técnica |
|---|---|---|---|
| **Endpoints HTTP** | `@RestController`, `@RequestMapping`, `ResponseEntity<T>`, `UriComponentsBuilder` | `@Path`, `@GET`/`@POST`/`@PUT`/`@DELETE`, `RestResponse<T>`, `@Context UriInfo` | `quarkus-rest` procesa el enrutamiento en tiempo de compilación sobre Vert.x, reduciendo consumo de memoria y latencia de arranque. |
| **Inyección de dependencias** | `@Service`, `@Autowired`, `@RequiredArgsConstructor` (Lombok) | `@ApplicationScoped`, constructores explícitos con `@Inject` | ArC valida el grafo CDI en compilación y elimina la reflexión en runtime. |
| **Descubrimiento polimórfico** | `List<ValidadorDeDuplicados>` inyectado por Spring | `jakarta.enterprise.inject.Instance<ValidadorDeDuplicados>` | En CDI estándar, `Instance<T>` es el mecanismo tipado para iterar todas las implementaciones activas de un contrato. |
| **Persistencia / Repositorios** | `JpaRepository<T, Long>`, `@Modifying(clearAutomatically = true)` | `PanacheRepository<T>` con `flush()`, `update(...)`, `clear()` | Mantiene la separación entre entidades y consultas sin depender de generación dinámica de proxies Spring Data. |
| **Paginación** | `org.springframework.data.domain.Page` y `@PageableDefault` | `PanacheQuery`, `PageResponse<T>` y `PaginacionRequest` | Preserva el contrato JSON (`content`, `totalElements`, `totalPages`, `first`, `last`) añadiendo validación por lista blanca sobre `sort`. |
| **Emisión y validación JWT** | `com.auth0:java-jwt` (`HMAC256` simétrico) + `OncePerRequestFilter` | `quarkus-smallrye-jwt` + `smallrye-jwt-build` (`RS256` RSA-2048) | Cumple con MicroProfile JWT RBAC 2.1: validación sin filtro manual y separación criptográfica entre clave privada (emisor) y pública (verificador). |
| **Usuario autenticado** | `Usuario implements UserDetails` + `@AuthenticationPrincipal` | `JsonWebToken` + `AuthenticatedUserProvider` | Desacopla la entidad JPA del framework de seguridad y evita consultas `SELECT` a `usuarios` en peticiones de solo lectura (`GET`). |
| **Hashing de contraseñas** | `BCryptPasswordEncoder` (Spring Security Crypto) | `BcryptUtil.bcryptHash` / `BcryptUtil.matches` (Quarkus Elytron) | Implementación nativa compatible con el formato modular `$2a$` de BCrypt sin arrastrar Spring Security. |
| **Manejo global de errores** | `@RestControllerAdvice` + `@ExceptionHandler` | `@ServerExceptionMapper` en `TratadorDeErrores` | Despacho directo registrado en build-time sin interceptores reflexivos. |
| **Entidades y Boilerplate** | Anotaciones Lombok (`@Getter`, `@Setter`, `@EqualsAndHashCode`) | Código Java 17 explícito en entidades + `record` en DTOs | Evita colisiones entre el procesador de anotaciones de Lombok y el *bytecode enhancement* de Hibernate/Panache. |
| **Pruebas automatizadas** | `@WebMvcTest` (`MockMvc`), `@DataJpaTest` (Flyway desactivado) | `@QuarkusTest` (REST Assured + `@TestTransaction` + Flyway activo) | Valida el pipeline HTTP/JWT real y las 8 migraciones SQL reales de Flyway en cada ejecución. |

---

## 3. Modelo de Datos y Migraciones Flyway

El esquema se construye incrementalmente mediante 8 scripts SQL ubicados en `src/main/resources/db/migration` (`quarkus.hibernate-orm.database.generation=none`, delegando el DDL exclusivamente a Flyway tanto en producción como en `%test`).

```mermaid
erDiagram
    PERFILES ||--o| USUARIOS : "perfil_id (UNIQUE)"
    USUARIOS ||--o{ TOPICOS : "autor_id"
    CURSOS ||--o{ TOPICOS : "curso_id"
    TOPICOS ||--o{ RESPUESTAS : "topico_id (ON DELETE CASCADE)"
    USUARIOS ||--o{ RESPUESTAS : "autor_id"

    PERFILES {
        bigint id PK
        varchar nombre
    }
    USUARIOS {
        bigint id PK
        varchar login
        varchar clave
        varchar email
        bigint perfil_id FK
    }
    CURSOS {
        bigint id PK
        varchar nombre
        varchar categoria
    }
    TOPICOS {
        bigint id PK
        varchar titulo
        text mensaje
        date fecha_creacion
        varchar status
        bigint autor_id FK
        bigint curso_id FK
        int num_respuestas
    }
    RESPUESTAS {
        bigint id PK
        text mensaje
        date fecha_creacion
        bigint autor_id FK
        bigint topico_id FK
        tinyint solucion
    }
```

### Historial de versiones Flyway

1. `V1__crear_tabla_usuarios.sql`: Creación inicial de `usuarios` (`id`, `login`, `clave`).
2. `V2__crear_tabla_topicos.sql`: Creación inicial de `topicos` y FK hacia `usuarios(id)`.
3. `V3__create-table-cursos.sql`: Creación de catálogo `cursos` (`id`, `nombre`, `categoria`).
4. `V4__alter-table-topicos-add-curso.sql`: Normalización de `topicos` reemplazando columna textual `curso` por FK `curso_id`.
5. `V5__create-table-perfiles.sql`: Creación de tabla `perfiles`.
6. `V6__alter-table-usuarios-add-email-and-profile.sql`: Adición de `email` y relación `1:1` única con `perfiles(id)`.
7. `V7__create-table-respuestas.sql`: Creación de `respuestas` con borrado en cascada (`ON DELETE CASCADE`) respecto a `topicos(id)`.
8. `V8__alter-table-topicos-add-num_respuestas.sql`: Columna desnormalizada `num_respuestas` en `topicos`.

### Sincronización de caché de primer nivel en actualizaciones masivas

En `TopicoRepository`, las operaciones `incrementarNumeroDeRespuestas` y `decrementarNumeroDeRespuestas` ejecutan sentencias JPQL `UPDATE` directas en base de datos. Dado que las consultas JPQL `UPDATE` no actualizan las instancias ya cargadas en el `PersistenceContext` de Hibernate, ambos métodos aplican:
1. `getEntityManager().flush()`: Fuerza la escritura de cambios pendientes previos antes del `UPDATE`.
2. `update(...)`: Ejecuta la modificación atómica en SQL (`num_respuestas = num_respuestas ± 1`).
3. `getEntityManager().clear()`: Desaloja la caché de primer nivel para garantizar que lecturas subsecuentes dentro de la misma transacción recuperen el valor actualizado.

---

## 4. Seguridad, Autenticación y Control de Fuerza Bruta

### Flujo de autenticación y autorización

```mermaid
sequenceDiagram
    participant C as Cliente
    participant AR as AutenticacionResource
    participant ALS as AuthLoginService
    participant ILS as IntentosLoginService
    participant UR as UsuarioRepository
    participant TS as TokenService
    participant TR as TopicoResource

    C->>AR: POST /login {login, clave}
    AR->>ALS: autenticarUsuario(dto)
    ALS->>ILS: estaBloqueado(login)
    alt Usuario bloqueado (>= 5 fallos en 15 min)
        ALS-->>C: 401 Unauthorized ("Se han superado la cantidad de intentos...")
    else No bloqueado
        ALS->>UR: findByLogin(login)
        ALS->>ALS: BcryptUtil.matches(clave, hash)
        alt Credenciales inválidas
            ALS->>ILS: inicioDeSesionFallido(login)
            ALS-->>C: 401 Unauthorized
        else Credenciales válidas
            ALS->>ILS: inicioDeSesionExitoso(login)
            ALS->>TS: generarToken(usuario) [RS256]
            ALS-->>C: 200 OK {jwtToken}
        end
    end

    C->>TR: POST /topicos (Authorization: Bearer jwtToken)
    Note over TR: SmallRye JWT verifica firma RSA pública,<br/>expiración, issuer="foro hub" y rol "USER"
    TR->>UR: AuthenticatedUserProvider.obtenerUsuarioActual()
    TR-->>C: 201 Created + Location: /topicos/{id}
```

### Estructura de Claims del Token JWT

- `iss`: `"foro hub"` (validado automáticamente contra `mp.jwt.verify.issuer`).
- `sub` y `upn`: `login` del usuario autenticado.
- `groups`: `["USER"]` (habilita autorización declarativa con `@RolesAllowed("USER")`).
- `id`: Identificador primario (`Long`) del usuario en base de datos.
- `exp` / `iat`: Vigencia de 2 horas desde el instante de emisión.

### Política de cierre por defecto

La propiedad `quarkus.security.jaxrs.deny-unannotated-endpoints=true` impone una postura *deny-by-default*: todo método Jakarta REST carece de acceso público a menos que declare explícitamente `@PermitAll` (`/login`, `/usuarios`) o `@RolesAllowed("USER")` (`/topicos`).

---

## 5. Manejo Centralizado de Errores (`TratadorDeErrores`)

`TratadorDeErrores` mapea excepciones de validación, negocio, seguridad y protocolo a respuestas HTTP deterministas:

| Excepción | Código HTTP | Cuerpo JSON de Respuesta | Origen |
|---|---|---|---|
| `ConstraintViolationException` | `400 Bad Request` | `[{"campo": "...", "error": "..."}]` | Fallo de Jakarta Bean Validation (`@Valid`) |
| `ValidationException` | `400 Bad Request` | `{"mensaje": "..."}` | Reglas de negocio (ej. tópico o usuario duplicado, `sort` inválido) |
| `ValidacionDeIntegridad` | `400 Bad Request` | `{"mensaje": "..."}` | Inconsistencias de integridad de dominio |
| `JsonProcessingException` | `400 Bad Request` | `{"mensaje": "JSON mal formado o estructura invalida."}` | Error sintáctico o de tipos al deserializar JSON con Jackson |
| `AuthenticationFailedException` | `401 Unauthorized` | `{"mensaje": "..."}` | Credenciales incorrectas o cuenta temporalmente bloqueada |
| `UnauthorizedException` | `401 Unauthorized` | *(vacío)* | Token JWT ausente, expirado o con firma RSA inválida |
| `AuthorizationException` | `403 Forbidden` | `{"mensaje": "..."}` | Intento de modificar o eliminar un tópico perteneciente a otro autor |
| `ForbiddenException` | `403 Forbidden` | *(vacío)* | Token válido sin el rol requerido en `@RolesAllowed` |
| `EntityNotFoundException` | `404 Not Found` | *(vacío)* | Tópico inexistente al consultar, actualizar o eliminar |
| `Exception` (fallback) | `500 Internal Server Error` | `{"mensaje": "Error inesperado, intenta mas tarde."}` | Errores técnicos no controlados (sin ocultar `WebApplicationException`) |

---

## 6. Estrategia de Testing

- **Validación del esquema real en `%test`:** H2 se ejecuta con `MODE=MySQL;DATABASE_TO_LOWER=TRUE` y `quarkus.flyway.migrate-at-start=true`, asegurando que los tests fallen inmediatamente si una entidad JPA diverge de las migraciones SQL `V1`–`V8`.
- **Tests de repositorios (`@TestTransaction`):** Ejecutan cada prueba dentro de una transacción JTA que realiza *rollback* automático al finalizar el método `@Test`.
- **Tests HTTP E2E (`REST Assured`):** Dado que las peticiones HTTP se procesan en hilos del servidor en transacciones independientes confirmadas, cada clase limpia el estado en `@BeforeEach` y `@AfterEach` mediante `QuarkusTransaction.requiringNew()` siguiendo el orden inverso de claves foráneas (`Respuesta` → `Topico` → `Usuario` → `Perfil` → `Curso`).
- **Abstracción temporal (`TestTicker`):** `IntentosLoginServiceTest` inyecta una implementación determinista de `com.google.common.base.Ticker`, permitiendo simular ventanas de bloqueo de 10 y 16 minutos en microsegundos sin esperas reales.
