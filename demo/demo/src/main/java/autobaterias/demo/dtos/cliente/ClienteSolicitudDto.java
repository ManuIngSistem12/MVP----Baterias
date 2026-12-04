package autobaterias.demo.dtos.cliente;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClienteSolicitudDto(
        @NotBlank @Pattern(regexp = "^[0-9]{5,15}$", message = "debe contener solo números, entre 5 y 15 dígitos") String cedula,
        @NotBlank @Size(max = 150) String nombreCompleto,
        @NotBlank @Size(max = 200) String direccion,
        @NotBlank @Email @Size(max = 100) String correo,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "debe contener entre 7 y 15 dígitos y puede iniciar con +") String telefono
) {
}
