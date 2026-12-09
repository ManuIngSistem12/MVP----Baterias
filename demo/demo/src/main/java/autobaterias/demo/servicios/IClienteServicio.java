package autobaterias.demo.servicios;

import autobaterias.demo.dtos.cliente.ClienteRespuestaDto;
import autobaterias.demo.dtos.cliente.ClienteSolicitudDto;
import java.util.List;

public interface IClienteServicio {

    List<ClienteRespuestaDto> listarTodos();

    ClienteRespuestaDto buscarPorCedula(String cedula);

    ClienteRespuestaDto registrar(ClienteSolicitudDto dto);
}
