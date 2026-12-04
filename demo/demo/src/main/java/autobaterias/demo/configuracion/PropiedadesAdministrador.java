package autobaterias.demo.configuracion;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "seguridad.administrador")
public record PropiedadesAdministrador(String username, String contrasena) {

    public boolean configurado() {
        return username != null && !username.isBlank() && contrasena != null && !contrasena.isBlank();
    }
}
