# Fase 3: repetir un pedido

## Problema

Un cliente quiere volver a comprar exactamente lo mismo que pidió anteriormente. A partir del ID de un pedido existente, se debe generar un nuevo pedido con los mismos productos y las mismas cantidades.

### Requerimientos

1. El nuevo pedido pasa otra vez por la validación de inventario, porque el stock puede haber cambiado.
2. El pedido original no se modifica.
3. La funcionalidad respeta la arquitectura y la lógica actuales del proyecto.
4. Se mantiene el manejo del `X-Trace-Id` para no perder la trazabilidad del flujo.
5. Hay pruebas unitarias que demuestran que funciona y que no se rompió lo existente.

### Reglas asumidas

- Solo el dueño puede repetir su pedido.
- Solo se repiten pedidos en estado `CONFIRMED`.
- Es todo o nada: si falta stock de un producto, no se reserva ninguno.

## Solución

`POST /api/v1/orders/{id}/reorder`, con token y sin body.

Order valida el dueño y el estado, lee los ítems del pedido original y reutiliza el flujo de creación, que reserva el stock en Inventory y registra el historial con el `traceId` de la petición.

| Caso | Respuesta | Pedido nuevo |
|---|---|---|
| Hay stock | 201 | `CONFIRMED` |
| Falta stock | 409 `STOCK_INSUFFICIENT` | `FAILED` |
| Un producto ya no existe | 404 `PRODUCT_NOT_FOUND` | `FAILED` |
| Inventory no responde | 503 `INVENTORY_UNAVAILABLE` | `PENDING` |
| El original no está en `CONFIRMED` | 409 `INVALID_STATE_TRANSITION` | No se crea |
| El original no existe o es de otro cliente | 404 `ORDER_NOT_FOUND` | No se crea |

### Limitaciones

- El pedido nuevo no guarda de qué pedido salió; la relación solo queda en los logs, por el `traceId`.
- Llamar dos veces al endpoint crea dos pedidos.
