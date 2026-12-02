# Backend Llama la Óptica (Spring Boot + MySQL + JWT)

## Requisitos
- Java 21 LTS (`java -version`)
- Maven (o usar el que trae IntelliJ / VS Code / Spring Tools)
- MySQL corriendo en `localhost:3306` (la BD `llama_optica` se crea sola)

## Cómo levantarlo
1. Ajusta usuario/clave de MySQL en `src/main/resources/application.properties`
   (o define las variables de entorno `DB_USER` y `DB_PASSWORD`).
2. `mvn spring-boot:run`
3. Swagger: http://localhost:8080/swagger-ui.html
4. Tests: `mvn test`

## Conectar el frontend

Configura `VITE_API_URL` en el frontend (por defecto `http://localhost:8080/api/v1`) y ejecuta Vite
en `http://localhost:5173`, origen permitido por CORS. Si cambias el puerto o el host del frontend,
actualiza `app.cors.allowed-origins` aquí o define esa propiedad en el entorno.

El inicio de sesión y registro son públicos. Las demás operaciones protegidas reciben el JWT como
`Authorization: Bearer <TOKEN>`; el cliente React lo añade automáticamente y Swagger permite autorizarlo
con el botón **Authorize**: ejecuta primero `POST /api/v1/auth/login`, copia el valor de `token` de la
respuesta y pégalo sin el prefijo `Bearer` (Swagger lo agrega). La compra es simulada: el backend calcula
el total y descuenta stock, pero no se conecta a Webpay ni a Mercado Pago.

La primera vez se cargan datos iniciales (`DataSeeder`):

| Rol | Correo | Clave |
|---|---|---|
| ADMINISTRADOR | admin@llamalaoptica.cl | Admin123 |
| VENDEDOR | vendedor@llamalaoptica.cl | Vendedor123 |
| CLIENTE | cliente@llamalaoptica.cl | Cliente123 |

## Modelo de datos
`USUARIO 1──N BOLETA 1──N DETALLE_BOLETA N──1 PRODUCTO N──1 CATEGORIA`

## Permisos por rol
| Endpoint | Público | CLIENTE | VENDEDOR | ADMINISTRADOR |
|---|:-:|:-:|:-:|:-:|
| POST /api/v1/auth/login, /register | ✔ | | | |
| GET /api/v1/productos, /categorias (+ detalle) | ✔ | ✔ | ✔ | ✔ |
| POST/PUT/DELETE productos y categorías | | | | ✔ |
| POST /api/v1/boletas (comprar) | | ✔ | | ✔ |
| GET /api/v1/boletas/mias | | ✔ | ✔ | ✔ |
| GET /api/v1/boletas (todas) | | | ✔ | ✔ |
| GET /api/v1/boletas/{id} | | solo las suyas | ✔ | ✔ |
| PUT /api/v1/boletas/{id}/estado | | | | ✔ |
| /api/v1/usuarios/** (CRUD) | | | | ✔ |
| POST /api/v1/auth/refresh | | ✔ | ✔ | ✔ |

## Probar con curl
```bash
# login
curl -X POST localhost:8080/api/v1/auth/login -H "Content-Type: application/json" \
  -d '{"email":"admin@llamalaoptica.cl","password":"Admin123"}'

# usar el token
curl localhost:8080/api/v1/usuarios -H "Authorization: Bearer <TOKEN>"


```
