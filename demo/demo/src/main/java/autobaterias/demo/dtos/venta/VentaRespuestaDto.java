package autobaterias.demo.dtos.venta;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record VentaRespuestaDto(
        Integer id,
        ClienteResumen cliente,
        BateriaResumen bateria,
        LocalDate fechaVenta,
        LocalDate fechaLimiteGarantia,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime fechaHoraRegistro,
        String registradoPor
) {

    public record ClienteResumen(String cedula, String nombreCompleto) {
    }

    public record BateriaResumen(String codigo, String nombre) {
    }
}
