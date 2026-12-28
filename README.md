# Foro-Hub API REST — Quarkus & Java 17

API REST para la gestión de un foro de discusión técnico con autenticación basada en **JSON Web Tokens (RS256)**, control de intentos de inicio de sesión, validación de reglas de negocio y persistencia relacional versionada con **Flyway**.

Este proyecto constituye la migración nativa desde Spring Boot 3 hacia **Quarkus 3.15 LTS** sobre **Java 17**.

Para el detalle arquitectónico, diagramas de flujo, modelo entidad-relación y decisiones técnicas de la migración, consultar [DOCUMENTACION.md](./DOCUMENTACION.md).

---

## Stack Tecnológico

- **Lenguaje y Runtime:** Java 17 (`--release 17`), Quarkus 3.15.1 (LTS)
- **Capa HTTP y JSON:** Quarkus REST (`quarkus-rest`) + Jackson (`quarkus-rest-jackson`)
- **Persistencia y ORM:** Hibernate ORM con Panache (`PanacheRepository`), MySQL 8+ (producción), H2 en memoria en modo MySQL (`%test`)
- **Migraciones de Esquema:** Flyway (`V1` a `V8`)
- **Validación:** Hibernate Validator (Jakarta Bean Validation 3.0)
- **Seguridad:** SmallRye JWT (MicroProfile JWT RBAC 2.1 con firma asimétrica `RS256`), Quarkus Elytron Security (`BcryptUtil`), Guava `LoadingCache` para bloqueo temporal por fuerza bruta
- **Testing:** JUnit 5, `@QuarkusTest`, `@TestTransaction`, Mockito y REST Assured

---

## Requisitos Previos

- **JDK 17** o superior instalado (`JAVA_HOME` configurado).
- **MySQL 8.x** (únicamente para ejecución en modo desarrollo/producción; la suite de tests utiliza H2 en memoria automáticamente).
- **Maven 3.9+** (opcional; el proyecto incluye Maven Wrapper `mvnw` / `mvnw.cmd`).

---

## Configuración e Instalación

### 1. Variables de entorno

La configuración en `src/main/resources/application.properties` está parametrizada mediante variables de entorno con valores por defecto para desarrollo local:

| Variable | Valor por defecto | Descripción |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/foro-hub` | Cadena de conexión JDBC a MySQL |
| `DB_USERNAME` | `root` | Usuario de MySQL |
| `DB_PASSWORD` | `root` | Contraseña de MySQL |
| `JWT_PUBLIC_KEY_LOCATION` | `publicKey.pem` | Ruta o recurso en classpath de la clave pública RSA (X.509) |
| `JWT_PRIVATE_KEY_LOCATION` | `privateKey.pem` | Ruta o recurso en classpath de la clave privada RSA (PKCS#8) |

### 2. Ejecución en modo desarrollo (Live Coding)

```powershell
# Windows (PowerShell)
.\mvnw.cmd quarkus:dev
```

```bash
# Linux / macOS
./mvnw quarkus:dev
```

### 3. Compilación y empaquetado de producción

```powershell
.\mvnw.cmd clean package
java -jar target/quarkus-app/quarkus-run.jar
```

### 4. Ejecución con Docker

Construcción multi-stage autónoma (sin requerir JDK/Maven en el host):

```bash
docker build -t foro-hub-quarkus:latest .

docker run --rm -p 8080:8080 \
  -e DB_URL="jdbc:mysql://host.docker.internal:3306/foro-hub" \
  -e DB_USERNAME="root" \
  -e DB_PASSWORD="root" \
  foro-hub-quarkus:latest
```

Construcción rápida usando el artefacto `fast-jar` ya compilado localmente (`target/quarkus-app`):

```bash
docker build -f src/main/docker/Dockerfile.jvm -t foro-hub-quarkus:jvm .
```

---

## Uso Rápido de la API (Endpoints)

### Políticas de acceso

| Método | Ruta | Seguridad | Estado Éxito | Descripción |
|---|---|---|---|---|
| `POST` | `/usuarios` | `@PermitAll` | `201 Created` | Registra un usuario nuevo con contraseña hasheada en BCrypt |
| `POST` | `/login` | `@PermitAll` | `200 OK` | Valida credenciales y emite un JWT `RS256` válido por 2 horas |
| `POST` | `/topicos` | `@RolesAllowed("USER")` | `201 Created` | Crea un tópico asociado al usuario del token JWT |
| `GET` | `/topicos` | `@RolesAllowed("USER")` | `200 OK` | Lista tópicos paginados (`page`, `size`, `sort`) |
| `GET` | `/topicos/{id}` | `@RolesAllowed("USER")` | `200 OK` | Retorna el detalle del tópico y sus respuestas paginadas |
| `PUT` | `/topicos` | `@RolesAllowed("USER")` | `200 OK` | Actualiza título, mensaje o estado (requiere ser el autor) |
| `DELETE` | `/topicos/{id}` | `@RolesAllowed("USER")` | `204 No Content` | Elimina un tópico existente (requiere ser el autor) |

### Ejemplos de payloads JSON

#### 1. Registro de usuario (`POST /usuarios`)
```json
{
  "login": "usuarioDemo",
  "clave": "Password1234",
  "email": "demo@forohub.com",
  "nombrePerfil": "PerfilDemo1"
}
```

#### 2. Autenticación (`POST /login`)
```json
{
  "login": "usuarioDemo",
  "clave": "Password1234"
}
```
Respuesta (`200 OK`):
```json
{
  "jwtToken": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

#### 3. Creación de tópico (`POST /topicos` con header `Authorization: Bearer <jwtToken>`)
```json
{
  "titulo": "Configuración de Panache en Quarkus",
  "mensaje": "¿Cuál es la diferencia entre Active Record y Repository en Panache?",
  "status": "OPEN",
  "curso": {
    "nombre": "Quarkus Backend",
    "categoria": "Java"
  }
}
```

#### 4. Listado paginado (`GET /topicos?page=0&size=2&sort=fechaCreacion,desc`)
```json
{
  "content": [
    {
      "id": 1,
      "titulo": "Configuración de Panache en Quarkus",
      "fechaCreacion": "2026-12-28T15:00:00.000+00:00",
      "status": "OPEN",
      "autor": {
        "id": 1,
        "perfil": "PerfilDemo1"
      },
      "curso": {
        "id": 1,
        "nombre": "Quarkus Backend",
        "categoria": "Java"
      },
      "cantRespuestas": 0
    }
  ],
  "page": 0,
  "size": 2,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true,
  "empty": false
}
```

#### 5. Actualización de tópico (`PUT /topicos` con header `Authorization: Bearer <jwtToken>`)
```json
{
  "id": 1,
  "titulo": "Configuración de Panache en Quarkus (Resuelto)",
  "mensaje": "Comparativa detallada entre PanacheEntity y PanacheRepository.",
  "status": "CLOSED"
}
```

---

## Ejecución de Tests

La suite ejecuta automáticamente las 8 migraciones reales de Flyway sobre una instancia H2 en memoria configurada con `MODE=MySQL`:

```powershell
.\mvnw.cmd test
```

### Cobertura de la suite (56 tests)

- **Persistencia (`@QuarkusTest` + `@TestTransaction`):** `TopicoRepositoryTest` (8), `UsuarioRepositoryTest` (4).
- **Recursos HTTP y Seguridad E2E (`@QuarkusTest` + REST Assured):** `TopicoResourceTest` (12), `AutenticacionResourceTest` (5), `UsuarioResourceTest` (3).
- **Servicios de Dominio y Validadores (JUnit 5 + Mockito):** `TopicoServiceTest` (9), `TopicosNoDuplicadosTest` (3).
- **Seguridad y JWT:** `TokenServiceTest` (3), `AuthLoginServiceTest` (4), `IntentosLoginServiceTest` (5).
