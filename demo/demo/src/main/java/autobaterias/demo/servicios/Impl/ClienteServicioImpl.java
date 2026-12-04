package autobaterias.demo.servicios.Impl;

import autobaterias.demo.dtos.cliente.ClienteRespuestaDto;
import autobaterias.demo.dtos.cliente.ClienteSolicitudDto;
import autobaterias.demo.excepciones.ConflictoExcepcion;
import autobaterias.demo.excepciones.RecursoNoEncontradoExcepcion;
import autobaterias.demo.mapeadores.ClienteMapeador;
import autobaterias.demo.repositorios.IClienteRepositorio;
import autobaterias.demo.servicios.IClienteServicio;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClienteServicioImpl implements IClienteServicio {

    private final IClienteRepositorio clienteRepositorio;
    private final ClienteMapeador clienteMapeador;

    @Override
    public List<ClienteRespuestaDto> listarTodos() {
        return clienteRepositorio.findAll().stream()
                .map(clienteMapeador::aRespuesta)
                .toList();
    }

    @Override
    public ClienteRespuestaDto buscarPorCedula(String cedula) {
        return clienteRepositorio.findByCedula(cedula.trim())
                .map(clienteMapeador::aRespuesta)
                .orElseThrow(() -> new RecursoNoEncontradoExcepcion("No existe un cliente con la cédula '%s'".formatted(cedula.trim())));
    }

    @Override
    @Transactional
    public ClienteRespuestaDto registrar(ClienteSolicitudDto dto) {
        String cedula = dto.cedula().trim();
        if (clienteRepositorio.existsByCedula(cedula)) {
            throw new ConflictoExcepcion("Ya existe un cliente con la cédula '%s'".formatted(cedula));
        }
        return clienteMapeador.aRespuesta(clienteRepositorio.save(clienteMapeador.aEntidad(dto)));
    }
}
