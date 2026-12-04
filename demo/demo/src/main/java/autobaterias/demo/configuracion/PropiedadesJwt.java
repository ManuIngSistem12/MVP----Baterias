package autobaterias.demo.configuracion;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "seguridad.jwt")
public record PropiedadesJwt(String secreto, long expiracionSegundos) {
}
