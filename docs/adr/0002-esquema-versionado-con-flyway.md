# ADR 0002: Esquema de base de datos versionado con Flyway

**Estado:** Aceptada

## Contexto

Cada integrante trabaja con su propia base de datos local y todas deben tener la misma estructura.

## Decisión

Definir el esquema en migraciones de Flyway (V1 a V7) y configurar Hibernate en modo `validate`, para que compruebe las tablas pero no las modifique.

## Consecuencias

- Una base vacía queda lista al arrancar la aplicación.
- Si las entidades no coinciden con las tablas, la aplicación no arranca.
- Una migración ya aplicada no se edita: todo cambio exige una nueva.
