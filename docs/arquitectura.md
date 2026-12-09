# Arquitectura (C4)

## Nivel 1: contexto

```mermaid
flowchart LR
    administradora(["Administradora<br/>[Persona]<br/>Registra ventas y atiende garantías"])
    sistema["AutoBaterías<br/>[Sistema]<br/>Registra baterías, clientes y ventas,<br/>y valida garantías"]
    administradora -->|"Registra ventas y valida garantías"| sistema
```

El cliente del negocio no usa el sistema: presenta su cédula y la administradora consulta sus compras. El MVP no se integra con sistemas externos.

## Nivel 2: contenedores

```mermaid
flowchart LR
    administradora(["Administradora<br/>[Persona]"])
    subgraph sistema["AutoBaterías"]
        web["Interfaz web<br/>[HTML, CSS y JavaScript]<br/>Formularios y consultas"]
        api["API REST<br/>[Java 21, Spring Boot 4]<br/>Autenticación y reglas de negocio"]
        bd[("Base de datos<br/>[PostgreSQL]<br/>Ventas, clientes y solicitudes")]
    end
    administradora -->|"Usa desde el navegador"| web
    web -->|"JSON sobre HTTP con token JWT"| api
    api -->|"JDBC"| bd
```

| Contenedor | Dónde está | Responsabilidad |
|---|---|---|
| Interfaz web | `demo/demo/src/main/resources/static` | Se ejecuta en el navegador. La entrega la misma aplicación Spring Boot. No contiene reglas de negocio. |
| API REST | `demo/demo/src/main/java` | Autentica, valida los datos y aplica las reglas de garantía. |
| Base de datos | `demo/demo/src/main/resources/dataBase/migrations` | Guarda la información e impide modificar las fechas de una venta. |

## Organización interna de la API

Cada petición recorre `controladores` → `servicios` → `repositorios`. Los controladores reciben y devuelven DTO; los `mapeadores` los convierten desde y hacia las entidades.

| Regla | Dónde se aplica |
|---|---|
| Fecha límite = fecha de venta + meses de garantía (RN-02) | `VentaServicioImpl.registrar` |
| Vigente o vencida (RN-05) y excepción entre 1 y 8 días (RN-06) | `EvaluadorGarantia.evaluar` |
| Solo la administradora autoriza excepciones | `ConfiguracionSeguridad` |
| Fechas de la venta inmutables (RNF-02) | Trigger `trg_venta_fechas_inmutables` (V6) |

Las decisiones detrás de este diseño están en [`adr/`](adr/README.md).
