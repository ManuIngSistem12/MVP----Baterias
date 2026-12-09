package autobaterias.demo.seguridad;

import autobaterias.demo.configuracion.ConfiguracionSeguridad;
import autobaterias.demo.configuracion.PropiedadesAdministrador;
import autobaterias.demo.entidades.Rol;
import autobaterias.demo.entidades.Usuario;
import autobaterias.demo.repositorios.IRolRepositorio;
import autobaterias.demo.repositorios.IUsuarioRepositorio;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class InicializadorAdministrador implements ApplicationRunner {

    private final PropiedadesAdministrador propiedades;
    private final IUsuarioRepositorio usuarioRepositorio;
    private final IRolRepositorio rolRepositorio;
    private final PasswordEncoder codificadorContrasena;

    @Override
    @Transactional
    public void run(ApplicationArguments argumentos) {
        if (!propiedades.configurado()) {
            log.warn("ADMIN_USERNAME y ADMIN_CONTRASENA no están definidos: no se crea la administradora inicial");
            return;
        }
        String username = propiedades.username().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepositorio.existsByUsername(username)) {
            return;
        }
        Rol administradora = rolRepositorio.findByNombreIgnoreCase(ConfiguracionSeguridad.ROL_ADMINISTRADORA)
                .orElseThrow(() -> new IllegalStateException("No existe el rol " + ConfiguracionSeguridad.ROL_ADMINISTRADORA));
        usuarioRepositorio.save(Usuario.builder()
                .identificacion(username)
                .nombre("Administradora")
                .apellido("Principal")
                .telefono("0000000")
                .correo(username + "@autobaterias.local")
                .username(username)
                .contrasena(codificadorContrasena.encode(propiedades.contrasena()))
                .rol(administradora)
                .build());
        log.info("Administradora inicial '{}' creada", username);
    }
}
