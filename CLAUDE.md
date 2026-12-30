# CLAUDE.md — Reto Pedidos (ForceTech)

## Cómo trabajar conmigo
- Antes de escribir código, explica el plan: qué servicio se toca, qué capas, qué archivos y por qué.
- Cambios pequeños y por capas: repository → service → controller → ruta en el Gateway (si aplica) → prueba.
- Respeta las convenciones del proyecto (abajo). No agregues dependencias nuevas sin avisar.
- Todo es reactivo: nunca uses `.block()`. Devuelve `Mono`/`Flux`.
- Si hay más de una forma de hacerlo, propón las opciones con su ventaja y su costo, y espera mi elección.
- Respuestas en español.

## Arquitectura
Microservicios con Docker Compose. De los servicios de aplicación, solo el Gateway publica puerto (Keycloak y Postgres también se publican para obtener el token y consultar la base desde el host).

| Servicio | Puerto | Rol |
|---|---|---|
| api-gateway | 8080 (publicado) | Spring Cloud Gateway. Valida el JWT, genera/propaga `X-Trace-Id`, enruta. Swagger agregado |
| order-service | 8081 (interno) | Pedidos, ítems e historial de estados. Base `orders_db` |
| inventory-service | 8082 (interno) | Productos y stock. Reserva/liberación atómica. Base `inventory_db` |
| keycloak | 8180 (host) / 8080 (red Docker) | Authorization Server. Realm `pedidos` |
| postgres | 5433 (host) / 5432 (red Docker) | Una base por servicio (database per service) |

Order llama a Inventory por HTTP con WebClient (`InventoryClient`, timeout 3 s). Los endpoints de reserva de Inventory NO están expuestos por el Gateway.

## Stack
Java 21, Spring Boot 4.2.1, Spring Cloud 2026.0.1, WebFlux, R2DBC (Postgres 17), Spring Security OAuth2 Resource Server (JWT), Keycloak 26.8.3, MapStruct 1.6.3, Lombok, springdoc 3.3.0, `spring-boot-starter-aspectj`, Micrometer context-propagation. Pruebas: JUnit + Mockito + StepVerifier + AssertJ.

## Convenciones
- Capas: controller → service (interfaz + `service.impl`) → repository. DTOs + mappers MapStruct. Builder con Lombok.
- Errores: formato uniforme (`timestamp`, `status`, `code`, `message`, `traceId`) manejado de forma centralizada. Códigos en uso:
  - Order e Inventory (enum `ErrorCode` de cada servicio): `VALIDATION_ERROR` (400), `PRODUCT_NOT_FOUND` (404), `STOCK_INSUFFICIENT` (409), `INTERNAL_ERROR` (500).
  - Solo Order: `ORDER_NOT_FOUND` (404), `INVALID_STATE_TRANSITION` (409), `ORDER_CONFLICT` (409), `INVENTORY_UNAVAILABLE` (503).
  - Solo Gateway (`SecurityConfig` y `GatewayErrorHandler`, sin enum): `UNAUTHORIZED` / `TOKEN_EXPIRED` (401), `FORBIDDEN` (403), `NOT_FOUND` (404), `SERVICE_UNAVAILABLE` (503), `INTERNAL_ERROR` (500).
  - Error nuevo: valor en `ErrorCode` (define el HTTP) + excepción que extiende `BusinessException`; `GlobalExceptionHandler` ya la maneja sin cambios. Si lo emite Inventory y Order debe distinguirlo, agregarlo también en `InventoryClient.toBusinessException` (si no, llega como `INVENTORY_UNAVAILABLE`).
- Estados del pedido en el enum `OrderStatus` con `canTransitionTo` (máquina de estados): PENDING, CONFIRMED, FAILED, CANCELLED. Un estado nuevo implica: enum + transiciones + los 3 CHECK de `schema.sql` (`orders_status_valid`, `history_to_status_valid`, `history_from_status_valid`) + `OrderStatusTest`. Las tablas usan `CREATE TABLE IF NOT EXISTS`: en una base ya creada el cambio no se aplica sin `docker compose down -v` (borra los datos) o un `ALTER TABLE`.
- Historial: cada cambio de estado guarda un registro con su `traceId`.
- Concurrencia: stock con `UPDATE ... WHERE stock >= :q` (atómico). Pedido con `@Version` (bloqueo optimista) → `ORDER_CONFLICT`.
- Transacciones: en Order con `TransactionalOperator`, por paso (métodos privados); en Inventory con `@Transactional` en `reserve` y `release` de `ReservationServiceImpl` (todo o nada). En Order, `create` no es transaccional a propósito (no abrir transacción durante la llamada HTTP).
- `customerId` = claim `sub` del JWT.
- Trazabilidad: `TraceIdFilter` (header → Context de Reactor), `TraceContextConfig` (Context → MDC), `logback-spring.xml` con `%X{traceId}`. WebClient reenvía token y traceId.
- AOP: `ServiceLoggingAspect` sobre la capa service (Order e Inventory).
- Esquema en `schema.sql` de cada servicio. Sin FK entre bases.

## Levantar y probar
```bash
docker compose down -v
docker compose up -d --build
docker compose ps          # esperar healthy
docker compose logs -f order-service
./mvnw clean test          # dentro de cada servicio
```
- Token: realm `pedidos`, client `postman-client` (público, password grant), usuario `julio` / `julio123`.
  `POST http://localhost:8180/realms/pedidos/protocol/openid-connect/token`
- Postman: `postman/reto-forcetech.postman_collection.json` + environment `reto2-forcetech` (Runner: 53/53).
- Swagger: `http://localhost:8080/swagger-ui.html` (vía Gateway).

## Limitaciones conocidas
- Sin transacción distribuida: si Inventory no responde, el pedido queda PENDING (503).
- `GET /{id}`, `GET /{id}/history` y `PATCH /{id}/cancel` de pedido no verifican el dueño (IDOR); el enunciado de la Fase 2 no lo pedía → si se pide, corregir comparando con `sub` y responder 404.
- Mejoras posibles: Saga/Outbox, idempotencia por `orderId`, reconciliación, WireMock/MockWebServer.

## Contexto del trabajo: Fase 3
- Este proyecto es la solución de un reto técnico ya entregado y aprobado (Fase 2): API Gateway + microservicios + OAuth 2.0, con Docker, pruebas y documentación.
- La Fase 3 es una prueba en vivo: un evaluador entrega un enunciado durante la llamada y hay que implementar un nuevo endpoint o funcionalidad sobre esta base, compartiendo pantalla.
- Se permite usar IA, herramientas de internet y el IDE de preferencia. El evaluador ve todo el proceso: el razonamiento y las decisiones importan tanto como el resultado.
- El ambiente ya está levantado con Docker Compose antes de empezar.
- Feedback de la Fase 2 a tener en cuenta: explicar mejor el diseño, el porqué de cada decisión, sus ventajas y sus costos.
- El tiempo es limitado: prioriza una solución que funcione, simple y coherente con la arquitectura actual, antes que una "perfecta".

## Orden de trabajo
1. Leer el enunciado y proponer el plan: servicio afectado, endpoint (método, ruta, request, response, códigos de error), capas y archivos a tocar, y por qué esa decisión de diseño (ventaja y costo).
2. Esperar mi confirmación antes de escribir código.
3. Implementar por capas, reutilizando lo existente (formato de error, mappers, TransactionalOperator, traceId, seguridad).
4. Reconstruir solo el servicio afectado (`docker compose up -d --build <servicio>`) e indicar cómo probarlo con curl o Postman.
5. Si da el tiempo, agregar un test unitario del caso principal.
6. Al final, resumir qué se hizo, las decisiones tomadas y sus limitaciones, en pocas líneas para explicarlo en voz alta.

## Reglas
- Si el enunciado es ambiguo, dime qué supuesto tomas en lugar de inventar requisitos.
- No romper lo que ya funciona: el Runner de Postman (53/53) y los tests existentes deben seguir pasando.
- Cambios pequeños y visibles; nada de refactors grandes que no pide el enunciado.