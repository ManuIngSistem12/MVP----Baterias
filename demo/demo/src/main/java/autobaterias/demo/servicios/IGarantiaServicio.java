package autobaterias.demo.servicios;

import autobaterias.demo.dtos.garantia.EvaluarGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.ExcepcionGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.HistorialGarantiaDto;
import autobaterias.demo.dtos.garantia.RechazoGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.SolicitudGarantiaRespuestaDto;
import autobaterias.demo.dtos.garantia.ValidacionGarantiaRespuestaDto;
import java.util.List;

public interface IGarantiaServicio {

    ValidacionGarantiaRespuestaDto validar(EvaluarGarantiaSolicitudDto dto, String usernameResponsable);

    SolicitudGarantiaRespuestaDto otorgar(EvaluarGarantiaSolicitudDto dto, String usernameResponsable);

    SolicitudGarantiaRespuestaDto registrarExcepcion(ExcepcionGarantiaSolicitudDto dto, String usernameResponsable);

    SolicitudGarantiaRespuestaDto rechazar(RechazoGarantiaSolicitudDto dto, String usernameResponsable);

    List<HistorialGarantiaDto> historial(Integer ventaId);
}
