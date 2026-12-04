package autobaterias.demo.mapeadores;

import autobaterias.demo.dtos.venta.VentaHistorialDto;
import autobaterias.demo.dtos.venta.VentaRespuestaDto;
import autobaterias.demo.entidades.Venta;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

@Component
public class VentaMapeador {

    public VentaRespuestaDto aRespuesta(Venta venta) {
        return new VentaRespuestaDto(
                venta.getId(),
                new VentaRespuestaDto.ClienteResumen(venta.getCliente().getCedula(), venta.getCliente().getNombreCompleto()),
                new VentaRespuestaDto.BateriaResumen(venta.getBateria().getCodigo(), venta.getBateria().getModelo()),
                venta.getFechaVenta(),
                venta.getFechaLimiteGarantia(),
                venta.getFechaHoraRegistro(),
                venta.getUsuario().getUsername());
    }

    public VentaHistorialDto aHistorial(Venta venta, LocalDate hoy) {
        return new VentaHistorialDto(
                venta.getId(),
                venta.getBateria().getCodigo(),
                venta.getBateria().getModelo(),
                venta.getFechaVenta(),
                venta.getFechaLimiteGarantia(),
                !hoy.isAfter(venta.getFechaLimiteGarantia()));
    }
}
