package autobaterias.demo.mapeadores;

import autobaterias.demo.dtos.cliente.ClienteRespuestaDto;
import autobaterias.demo.dtos.cliente.ClienteSolicitudDto;
import autobaterias.demo.entidades.Cliente;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class ClienteMapeador {

    public ClienteRespuestaDto aRespuesta(Cliente cliente) {
        return new ClienteRespuestaDto(
                cliente.getId(),
                cliente.getCedula(),
                cliente.getNombreCompleto(),
                cliente.getDireccion(),
                cliente.getCorreo(),
                cliente.getTelefono());
    }

    public Cliente aEntidad(ClienteSolicitudDto dto) {
        return Cliente.builder()
                .cedula(dto.cedula().trim())
                .nombreCompleto(dto.nombreCompleto().trim())
                .direccion(dto.direccion().trim())
                .correo(dto.correo().trim().toLowerCase(Locale.ROOT))
                .telefono(dto.telefono().trim())
                .build();
    }
}
