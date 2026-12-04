package autobaterias.demo.dtos.autenticacion;

import jakarta.validation.constraints.NotBlank;

public record LoginSolicitudDto(
        @NotBlank String username,
        @NotBlank String password
) {
}
