package autobaterias.demo.dtos.garantia;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ExcepcionGarantiaSolicitudDto(
        @NotNull @Positive Integer ventaId,
        @NotBlank @Size(max = 500) String observacion,
        LocalDate fechaSolicitud
) {
}
