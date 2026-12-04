package autobaterias.demo.dtos.venta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record VentaSolicitudDto(
        @NotBlank String cedulaCliente,
        @NotBlank String codigoBateria,
        @NotNull LocalDate fechaVenta
) {
}
