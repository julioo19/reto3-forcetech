# Reto técnico ForceTech – Fase 2
## API Gateway + Microservicios + OAuth 2.0

**Autor:** Julio Cesar Montalvan

Sistema de gestión de pedidos con microservicios reactivos: registrar pedidos, consultar su estado e historial y cancelarlos, validando el stock contra un servicio de inventario. Todo el tráfico entra por un API Gateway protegido con OAuth 2.0 (JWT emitido por Keycloak).

---

## 1. Cómo levantarlo

**Requisitos:** Docker y Docker Compose. No hace falta tener Java ni Maven instalados: se compila dentro de Docker.

```bash
docker compose up --build -d
docker compose ps        # esperar a que inventory-service y order-service estén "healthy" (1–2 min)
```

| Qué | URL |
|---|---|
| API Gateway (único punto público) | http://localhost:8080 |
| Swagger UI (Order + Inventory) | http://localhost:8080/swagger-ui.html |
| Keycloak (obtener token / consola admin) | http://localhost:8180 (admin / admin) |

Para apagar: `docker compose down` (conserva los datos) o `docker compose down -v` (borra también la base de datos).

### Obtener un token

```bash
curl -X POST http://localhost:8180/realms/pedidos/protocol/openid-connect/token \
  -d grant_type=password -d client_id=postman-client \
  -d username=julio -d password=julio123
```

Usuario de prueba: **julio / julio123** (realm `pedidos`, rol `USER`). El token dura 15 minutos.

### Ejemplo

```bash
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  -d '{ "items": [ { "productId": 1, "quantity": 2 } ] }'
```

---

## 2. Arquitectura

![Arquitectura](docs/arquitectura.png)

<details>
<summary>Código Mermaid del diagrama (editable)</summary>

```mermaid
flowchart LR
    C["Cliente <br/> Postman / Swagger"] -->|"JWT Bearer"| GW["API Gateway <br/> :8080 (único puerto público)"]
    C -.->|"obtener token"| KC["Keycloak <br/> :8180"]
    GW -->|"/api/v1/orders/**"| OS["Order Service <br/> :8081 (interno)"]
    GW -->|"/api/v1/inventory/products/**"| IS["Inventory Service <br/> :8082 (interno)"]
    OS -->|"WebClient <br/> token + X-Trace-Id"| IS
    OS --> ODB[("orders_db")]
    IS --> IDB[("inventory_db")]
    GW -.->|"llaves JWKS"| KC
    OS -.->|"llaves JWKS"| KC
    IS -.->|"llaves JWKS"| KC
    style C fill:#1f2024,stroke:#1f2024,color:#fff
    style GW fill:#e8a23b,stroke:#e8a23b,color:#fff
    style OS fill:#4ba3c7,stroke:#4ba3c7,color:#fff
    style IS fill:#4ba3c7,stroke:#4ba3c7,color:#fff
    style KC fill:#d9635f,stroke:#d9635f,color:#fff
    style ODB fill:#3b7d45,stroke:#3b7d45,color:#fff
    style IDB fill:#3b7d45,stroke:#3b7d45,color:#fff
```

</details>

Las líneas punteadas son tráfico hacia Keycloak: el cliente pide el token, y cada servicio descarga las llaves públicas (JWKS) para validar la firma del JWT.

| Componente | Responsabilidad |
|---|---|
| **API Gateway** | Enrutamiento, validación del JWT, generación/propagación del `X-Trace-Id`, formato de errores. Sin lógica de negocio. |
| **Order Service** | Pedidos, máquina de estados, historial de cambios. Consulta y reserva stock en Inventory. |
| **Inventory Service** | Productos y stock. Reserva y liberación atómica de stock. |
| **Keycloak** | Servidor de autorización (realm, cliente, usuario y rol importados automáticamente). |
| **PostgreSQL** | Una base por servicio (`orders_db`, `inventory_db`): *database per service*, sin claves foráneas entre servicios. |

---

## 3. Stack

- Java 21
- Spring Boot 4.2.1
- Spring WebFlux
- Spring Cloud Gateway (2026.0.1)
- Spring Security (OAuth2 Resource Server, JWT)
- Spring Data R2DBC
- PostgreSQL 17
- Keycloak 26
- MapStruct
- Lombok
- springdoc-openapi 3
- AspectJ (AOP)
- Logback
- JUnit 5
- Mockito
- Reactor Test
- Docker / Docker Compose

---

## 4. API (todo a través del Gateway, con `Authorization: Bearer <token>`)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/v1/orders` | Registrar pedido (`{ "items": [ { "productId", "quantity" } ] }`) |
| GET | `/api/v1/orders/{id}` | Consultar pedido y su estado |
| GET | `/api/v1/orders/{id}/history` | Historial de cambios de estado |
| PATCH | `/api/v1/orders/{id}/cancel` | Cancelar pedido |
| GET | `/api/v1/inventory/products` | Listar productos |
| GET | `/api/v1/inventory/products/{id}` | Consultar producto |
| GET | `/api/v1/inventory/products/{id}/availability?quantity=N` | Consultar disponibilidad |

Los endpoints de reserva de stock (`/api/v1/inventory/reservations`) son **internos**: solo los usa Order Service y el Gateway no los expone.

**Datos semilla:** LAP-001 (id 1, stock 10), MOU-001 (id 2, stock 50), KEY-001 (id 3, stock 5), MON-001 (id 4, stock 0).

### Flujo de creación

1. Order guarda el pedido en `PENDING` (con sus ítems y el primer registro de historial) en una transacción.
2. Llama a Inventory para **reservar** el stock de todos los ítems.
3. Si la reserva es exitosa → `CONFIRMED`. Si Inventory la rechaza (stock insuficiente o producto inexistente) → `FAILED` y se devuelve el error al cliente.
4. Si Inventory no responde → `503`, el pedido queda en `PENDING`.

### Estados

![Estados del pedido](docs/estados.png)

<details>
<summary>Código Mermaid del diagrama (editable)</summary>

```mermaid
stateDiagram-v2
    [*] --> PENDING: pedido registrado
    PENDING --> CONFIRMED: stock reservado
    PENDING --> FAILED: Inventory rechaza
    PENDING --> CANCELLED: cancelado por el cliente
    CONFIRMED --> CANCELLED: cancelado (devuelve stock)
    CANCELLED --> [*]
    FAILED --> [*]
    classDef pending fill:#e8a23b,stroke:#e8a23b,color:#fff
    classDef confirmed fill:#3b7d45,stroke:#3b7d45,color:#fff
    classDef cancelled fill:#1f2024,stroke:#1f2024,color:#fff
    classDef failed fill:#d9635f,stroke:#d9635f,color:#fff
    class PENDING pending
    class CONFIRMED confirmed
    class CANCELLED cancelled
    class FAILED failed
```

</details>

`CANCELLED` y `FAILED` son estados finales. Cancelar un pedido `CONFIRMED` **devuelve el stock** a Inventory. Cualquier otra transición (por ejemplo, cancelar dos veces) responde `409 INVALID_STATE_TRANSITION`.

---

## 5. Errores

Formato único en todos los servicios y en el Gateway:

```json
{ "timestamp": "...", "status": 409, "code": "STOCK_INSUFFICIENT",
  "message": "Stock insuficiente para el producto: 1, solicitado: 999", "traceId": "..." }
```

| Código | HTTP | Cuándo |
|---|---|---|
| `VALIDATION_ERROR` | 400 | Datos inválidos (ítems vacíos, cantidad ≤ 0, etc.) |
| `UNAUTHORIZED` / `TOKEN_EXPIRED` | 401 | Token ausente, inválido o expirado |
| `FORBIDDEN` | 403 | Acceso denegado |
| `ORDER_NOT_FOUND` / `PRODUCT_NOT_FOUND` / `NOT_FOUND` | 404 | Recurso inexistente |
| `STOCK_INSUFFICIENT` | 409 | No hay stock suficiente |
| `INVALID_STATE_TRANSITION` | 409 | Transición de estado no permitida |
| `ORDER_CONFLICT` | 409 | Modificación concurrente del mismo pedido (bloqueo optimista) |
| `INVENTORY_UNAVAILABLE` / `SERVICE_UNAVAILABLE` | 503 | Servicio de destino caído |
| `INTERNAL_ERROR` | 500 | Error no controlado |

---

## 6. Trazabilidad (`X-Trace-Id`)

- El Gateway **recibe** el header `X-Trace-Id` (si es válido) o **genera** un UUID.
- Lo **propaga** a Order y de Order a Inventory (filtro del WebClient).
- Se devuelve en el **header de cada respuesta**, en el **body de los errores**, se guarda en el **historial** del pedido y aparece en los **logs** de los tres servicios (`[traceId]` en el patrón de Logback).
- En WebFlux el request cambia de hilo; el traceId viaja en el **Context de Reactor** y se copia al MDC con la propagación automática de contexto (`context-propagation`).

---

## 7. Seguridad

- **Gateway:** valida firma, expiración y emisor del JWT antes de enrutar. Responde 401/403 con el formato de error.
- **Order e Inventory también validan el JWT** (defensa en profundidad): no confían ciegamente en que la petición vino del Gateway.
- **Token relay:** Order reenvía el token del usuario al llamar a Inventory.
- **Red:** solo el Gateway publica puerto. Order (8081) e Inventory (8082) no son accesibles desde fuera de Docker.
- **Docker:** el emisor del token es `http://localhost:8180/...` (se obtiene desde fuera), pero dentro de la red Keycloak es `keycloak:8080`. Se separan `issuer-uri` (qué `iss` aceptar) y `jwk-set-uri` (de dónde descargar las llaves) mediante variables de entorno.

---

## 8. Decisiones técnicas

- **WebFlux + R2DBC:** comunicación síncrona (request-response) pero **no bloqueante** de punta a punta.
- **Reserva atómica de stock:** un único `UPDATE ... SET stock = stock - :qty WHERE id = :id AND stock >= :qty`. Si afecta 0 filas, no había stock. Evita condiciones de carrera sin bloqueos explícitos. Las reservas de varios ítems van en una transacción (todo o nada).
- **Bloqueo optimista** (`@Version`) en los pedidos para detectar modificaciones concurrentes.
- **`TransactionalOperator`** en lugar de `@Transactional` en métodos privados (los proxies de Spring no los interceptan).
- **Arquitectura en capas** (controller → service → repository), DTOs como `record` y mapeo con **MapStruct**.
- **Máquina de estados en el enum** `OrderStatus.canTransitionTo(...)`.
- **Excepciones de dominio** con un `ErrorCode` (que define el status HTTP) y un `@RestControllerAdvice` por servicio.
- **AOP:** `ServiceLoggingAspect` registra cada llamada a los services con su duración, midiendo desde la suscripción (`Mono.defer`) para que el tiempo sea real en código reactivo.
- **OpenAPI:** cada servicio publica su especificación; el Gateway sirve un **único Swagger UI** que las agrega a través de sus propias rutas (no se abre ningún puerto extra).
- **Docker:** imágenes multi-stage (Maven + JDK para compilar, solo JRE Alpine para ejecutar), usuario no root, memoria limitada (`-Xmx256m`), healthchecks y arranque ordenado con `depends_on: service_healthy`.

---

## 9. Pruebas

**Unitarias (24):** JUnit 5 + Mockito + StepVerifier + AssertJ, sin levantar Spring ni base de datos.

| Clase | Qué cubre |
|---|---|
| `OrderStatusTest` (11) | Todas las transiciones válidas e inválidas (test parametrizado) |
| `ReservationServiceImplTest` (5) | Reserva OK, sin stock, producto inexistente, cantidad inválida, liberación |
| `OrderServiceImplTest` (5) | Crear → CONFIRMED, sin stock → FAILED, cancelar con devolución de stock, cancelación duplicada, pedido inexistente |
| `TraceIdFilterTest` (3) | Gateway: respeta un `X-Trace-Id` válido, genera un UUID si falta y reemplaza uno inválido |

```bash
cd order-service && ./mvnw test       # 16 tests
cd inventory-service && ./mvnw test   # 5 tests
cd api-gateway && ./mvnw test         # 3 tests
```

No necesitan Docker ni base de datos levantados.

### Pruebas de concurrencia (con el sistema levantado)

Se ejecutan con `curl` en paralelo (Git Bash / Linux / macOS). Primero se obtiene un token:

```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/pedidos/protocol/openid-connect/token \
  -d grant_type=password -d client_id=postman-client -d username=julio -d password=julio123 \
  | sed -E 's/.*"access_token":"([^"]+)".*/\1/')
```

**1. Reserva atómica (sin sobreventa).** El producto 3 tiene stock 5; se lanzan 10 pedidos de 1 unidad a la vez:

```bash
for i in $(seq 1 10); do
  curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/api/v1/orders \
    -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
    -d '{"items":[{"productId":3,"quantity":1}]}' &
done; wait
```

Resultado obtenido: **5 × `201` y 5 × `409`**, stock final **0** (nunca negativo).

**2. Bloqueo optimista (sin doble cancelación).** Sobre un pedido `CONFIRMED`, dos cancelaciones simultáneas:

```bash
for i in 1 2; do
  curl -s -w "\n%{http_code}\n" -X PATCH http://localhost:8080/api/v1/orders/<id>/cancel \
    -H "Authorization: Bearer $TOKEN" &
done; wait
```

Resultado obtenido: **`200` + `409 ORDER_CONFLICT`** ("El pedido fue modificado por otra operación") y el stock devuelto **una sola vez**. Según cuánto coincidan las peticiones, el 409 también puede ser `INVALID_STATE_TRANSITION`; en ambos casos no hay doble devolución.

> **Sugerencia:** si ya compilaste el proyecto antes y luego moviste o borraste clases de test, usa `./mvnw clean test`. `clean` elimina la carpeta `target/`, donde pueden quedar clases compiladas antiguas que Maven seguiría ejecutando.

**Manuales / integración:** colección de Postman incluida (`postman/`), con el request para obtener el token y un request por escenario (éxito, stock insuficiente, producto inexistente, datos inválidos, transición inválida, sin token, etc.). Todo apunta a `{{base_url}}` (el Gateway).

---

## 10. Estructura

```
reto-pedidos-julio_cesar_montalvan/
├── docker-compose.yml
├── pom.xml                      # agregador de los 3 módulos
├── docs/                     # diagramas (PNG) usados en este README
├── infra/
│   ├── postgres/init.sql        # crea orders_db e inventory_db
│   └── keycloak/realm-pedidos.json
├── api-gateway/
├── order-service/
├── inventory-service/
└── postman/
```

Cada servicio: `Dockerfile`, `src/main/java/com/julio/<servicio>/{config, controller, service, repository, domain, dto, mapper, exception, filter, aspect, client}` y `src/main/resources/{application.yaml, logback-spring.xml, schema.sql, data.sql}`.

---

## 11. Limitaciones conocidas

Cada servicio es consistente por dentro (transacciones, `UPDATE` atómico y bloqueo optimista), pero **el flujo entre Order e Inventory no es una transacción**: son dos bases de datos distintas y no hay transacción distribuida. Si un paso se confirma y el siguiente falla, las dos bases quedan contando historias distintas:

| Escenario | Resultado |
|---|---|
| Inventory reserva el stock, pero Order falla al guardar `CONFIRMED` | Stock descontado y pedido en `PENDING` |
| Timeout (3 s) de la reserva, aunque Inventory sí la procesó tarde | Stock descontado y pedido en `PENDING` (503) |
| Cancelar: Order guarda `CANCELLED`, pero Inventory no responde al liberar | Pedido `CANCELLED` y **stock no devuelto** (verificado: 503 `INVENTORY_UNAVAILABLE`) |
| `release` invocado dos veces | Inventory no es idempotente y sumaría dos veces (Order lo evita con la máquina de estados y el bloqueo optimista) |

Cambiar el orden de los pasos solo traslada el problema. La solución es la que se describe en *Mejoras futuras*: **Saga** con compensaciones, **Outbox** (el evento "liberar stock" se guarda en la misma transacción que el `CANCELLED` y se reintenta hasta que Inventory lo procese) y un proceso de **reconciliación** de pedidos inconsistentes.

---

## 12. Mejoras futuras

- Patrón **Saga / Outbox** con mensajería (Kafka) para no depender de la disponibilidad síncrona de Inventory.
- **Resilience4j** (circuit breaker, reintentos) en la llamada a Inventory.
- Reconciliar pedidos que queden en `PENDING` si Inventory no respondió.
- Reservas y liberaciones **idempotentes** en Inventory (registrar la reserva por `orderId`), para que un reintento no descuente ni devuelva stock dos veces.
- Autorización por roles (`hasRole`) leyendo `realm_access.roles` de Keycloak y validación del claim `aud`.
- Keycloak con base de datos persistente y usuarios de BD distintos por servicio.
- Tracing distribuido estándar (Micrometer Tracing + OpenTelemetry) y logs en JSON para un stack ELK.
- Documentar las respuestas de error en OpenAPI (`@ApiResponse`) y desactivar `/v3/api-docs` en producción.
- Tests de integración con Testcontainers y tests de controllers con `WebTestClient`.
- Tests de integración del Gateway (`@SpringBootTest` + `WebTestClient` + WireMock simulando los servicios de destino) para validar rutas, seguridad y filtros juntos.
- Tests del `InventoryClient` con `MockWebServer`: verificar que un 409 `STOCK_INSUFFICIENT` se traduzca a la excepción de dominio y que un timeout o un servicio caído den `INVENTORY_UNAVAILABLE`.
- Cache mounts de BuildKit en los Dockerfiles (`RUN --mount=type=cache,target=/root/.m2`) para no volver a descargar todas las dependencias cuando cambia el `pom.xml`; en CI, caché de `~/.m2` o de capas entre ejecuciones.