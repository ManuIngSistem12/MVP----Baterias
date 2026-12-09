# Backlog pendiente

Los requisitos RF-01 a RF-08 están implementados. Esto es lo que queda para quien continúe el proyecto. La prioridad es una propuesta del equipo de desarrollo y debe confirmarse con el negocio.

## Preguntas abiertas para el negocio

| ID | Pregunta | Estado actual |
|---|---|---|
| P-01 | ¿Cuántos clientes se quejan hoy por garantías? | Sin línea base: no se puede medir la disminución de quejas. |
| P-02 | ¿El sistema debe controlar entradas y salidas de inventario? | Solo se descuenta una existencia por venta. |
| P-03 | ¿Quiénes pueden autorizar excepciones? | Solo usuarios con rol `ADMINISTRADORA`. |

## Trabajo pendiente

| Orden | Prioridad | Ítem | Por qué |
|---|---|---|---|
| 1 | Alta | Cambio de contraseña por el propio usuario | Hoy no existe ningún endpoint para cambiarla. |
| 2 | Alta | Procedimiento para corregir una venta mal digitada | Las fechas son inmutables y no hay anulación de ventas. |
| 3 | Media | Renovación del token | La sesión vence a la hora y obliga a ingresar de nuevo. |
| 4 | Media | Control completo de inventario (RF pendiente de P-02) | Faltan entradas, ajustes e historial de movimientos. |
| 5 | Media | Edición de clientes | Solo se pueden registrar y consultar. |
| 6 | Baja | Gestión de usuarios y roles desde la interfaz web | Hoy solo se hace por la API. |
| 7 | Baja | Alertas de vencimiento y reportes | Excluidos del MVP (D-09). |
| 8 | Baja | Facturación electrónica, código QR y portal del cliente | Excluidos del MVP (D-09). |

## Verificación de RNF-06

La búsqueda de compras por cédula debe responder en 2 segundos o menos con 5.000 ventas. Se midió el 08/12/2026 en un equipo local, con 1.000 clientes, 5.000 ventas y 200 consultas seguidas a `GET /ventas?cedula=`:

| Primera consulta (la más lenta) | Mediana | Percentil 95 |
|---|---|---|
| 46,7 ms | 5,6 ms | 8,8 ms |

La medición fue con un solo usuario; no se probó con usuarios simultáneos.
