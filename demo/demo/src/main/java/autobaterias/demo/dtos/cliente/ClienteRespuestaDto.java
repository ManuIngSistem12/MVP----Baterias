package autobaterias.demo.dtos.cliente;

public record ClienteRespuestaDto(
        Integer id,
        String cedula,
        String nombreCompleto,
        String direccion,
        String correo,
        String telefono
) {
}
