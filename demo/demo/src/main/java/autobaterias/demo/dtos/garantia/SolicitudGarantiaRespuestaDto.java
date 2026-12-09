package autobaterias.demo.dtos.garantia;

import autobaterias.demo.entidades.ResultadoGarantia;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record SolicitudGarantiaRespuestaDto(
        Integer id,
        Integer ventaId,
        ResultadoGarantia resultado,
        String motivoRechazo,
        LocalDate fechaSolicitud,
        Integer diasVencimiento,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime fechaHoraRegistro,
        String autorizadoPor
) {
}
