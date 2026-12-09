# ADR 0004: Fechas de la venta inmutables en la base de datos

**Estado:** Aceptada

## Contexto

El problema original incluye fechas de garantía alteradas. La fecha de venta y la fecha límite no pueden editarse una vez registradas (RNF-02).

## Decisión

No ofrecer un endpoint para modificar ventas y agregar el trigger `trg_venta_fechas_inmutables`, que rechaza cualquier actualización de esas dos columnas.

## Consecuencias

- La protección se mantiene aunque alguien ejecute un `UPDATE` directo en la base de datos.
- Un error al digitar la fecha no se puede corregir desde la aplicación. El procedimiento de corrección queda en el backlog.
- El trigger usa PL/pgSQL, propio de PostgreSQL.
