package autobaterias.demo.seguridad;

import autobaterias.demo.entidades.Usuario;
import autobaterias.demo.excepciones.NoAutorizadoExcepcion;
import autobaterias.demo.repositorios.IUsuarioRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ResolutorUsuarioActual {

    private final IUsuarioRepositorio usuarioRepositorio;

    public Usuario resolver(String username) {
        return usuarioRepositorio.findByUsername(username)
                .filter(Usuario::getActivo)
                .orElseThrow(() -> new NoAutorizadoExcepcion("El usuario del token no existe o está deshabilitado"));
    }
}
