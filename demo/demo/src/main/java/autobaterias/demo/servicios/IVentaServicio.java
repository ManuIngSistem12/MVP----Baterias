package autobaterias.demo.servicios;

import autobaterias.demo.dtos.venta.VentaHistorialDto;
import autobaterias.demo.dtos.venta.VentaRespuestaDto;
import autobaterias.demo.dtos.venta.VentaSolicitudDto;
import java.util.List;

public interface IVentaServicio {

    VentaRespuestaDto registrar(VentaSolicitudDto dto, String usernameResponsable);

    List<VentaHistorialDto> historialPorCedula(String cedula);

    VentaRespuestaDto buscarPorId(Integer id);
}
