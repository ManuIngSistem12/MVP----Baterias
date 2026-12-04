package autobaterias.demo.dtos.garantia;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

public record EvaluarGarantiaSolicitudDto(
        @NotNull @Positive Integer ventaId,
        @NotNull LocalDate fechaSolicitud
) {
}
