package autobaterias.demo.mapeadores;

import autobaterias.demo.dtos.garantia.HistorialGarantiaDto;
import autobaterias.demo.dtos.garantia.SolicitudGarantiaRespuestaDto;
import autobaterias.demo.entidades.SolicitudGarantia;
import org.springframework.stereotype.Component;

@Component
public class GarantiaMapeador {

    public SolicitudGarantiaRespuestaDto aRespuesta(SolicitudGarantia solicitud) {
        return new SolicitudGarantiaRespuestaDto(
                solicitud.getId(),
                solicitud.getVenta().getId(),
                solicitud.getResultado(),
                solicitud.getMotivoRechazo(),
                solicitud.getFechaSolicitud(),
                solicitud.getDiasVencimiento(),
                solicitud.getFechaHoraRegistro(),
                solicitud.getUsuario().getUsername());
    }

    public HistorialGarantiaDto aHistorial(SolicitudGarantia solicitud) {
        return new HistorialGarantiaDto(
                solicitud.getId(),
                solicitud.getVenta().getId(),
                solicitud.getResultado(),
                solicitud.getMotivoRechazo(),
                solicitud.getFechaSolicitud(),
                solicitud.getDiasVencimiento(),
                solicitud.getFechaHoraRegistro(),
                solicitud.getUsuario().getUsername());
    }
}
