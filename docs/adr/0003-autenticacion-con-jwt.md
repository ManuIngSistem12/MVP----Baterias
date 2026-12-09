# ADR 0003: Autenticación sin estado con JWT

**Estado:** Aceptada

## Contexto

Los datos personales solo pueden verlos usuarios autenticados (RNF-04) y cada operación debe conservar su responsable (RNF-01).

## Decisión

Emitir al iniciar sesión un token JWT firmado con HS256, válido por una hora. El responsable de una venta o solicitud se toma del token y nunca del cuerpo de la petición. Las contraseñas se guardan con BCrypt.

## Consecuencias

- Nadie puede registrar una operación a nombre de otra persona enviando otro dato.
- El servidor no guarda sesiones.
- No hay renovación: al vencer el token se debe iniciar sesión de nuevo.
- La clave `JWT_SECRETO` es obligatoria y no se sube al repositorio.
