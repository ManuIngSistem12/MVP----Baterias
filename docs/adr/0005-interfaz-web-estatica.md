# ADR 0005: Interfaz web estática servida por la API

**Estado:** Aceptada

## Contexto

La administradora necesita una interfaz para usar el sistema. El alcance es pequeño: cinco secciones con formularios y tablas.

## Decisión

Hacer la interfaz con HTML, CSS y JavaScript sin framework, servida por la misma aplicación Spring Boot.

## Consecuencias

- Se ejecuta y se entrega una sola aplicación, sin paso de compilación adicional ni configuración de CORS.
- La interfaz usa los mismos endpoints que Postman; las reglas siguen en el backend.
- El token se guarda en `sessionStorage` y se pierde al cerrar la pestaña.
- Si la interfaz crece mucho, convendrá evaluar un framework.
