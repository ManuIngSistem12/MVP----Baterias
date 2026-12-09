# ADR 0001: API REST en capas con Spring Boot y PostgreSQL

**Estado:** Aceptada

## Contexto

El negocio necesita registrar ventas relacionadas con un cliente, una batería y un responsable. Las validaciones críticas deben ejecutarse en el backend (RNF-05).

## Decisión

Construir una API REST con Java 21 y Spring Boot 4, separada en controladores, servicios y repositorios, con PostgreSQL como base de datos relacional. La regla de vigencia se aísla en `EvaluadorGarantia`.

## Consecuencias

- Las reglas se prueban sin levantar el servidor ni la base de datos.
- Las llaves foráneas garantizan que toda venta tenga cliente, batería y responsable.
- Hay más clases (DTO, mapeadores, interfaces) que en una solución sin capas.
