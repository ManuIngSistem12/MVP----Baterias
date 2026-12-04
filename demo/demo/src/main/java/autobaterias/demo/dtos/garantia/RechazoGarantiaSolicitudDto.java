package autobaterias.demo.dtos.garantia;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record RechazoGarantiaSolicitudDto(
        @NotNull @Positive Integer ventaId,
        @NotBlank @Size(max = 500) String motivo,
        LocalDate fechaSolicitud
) {
}
