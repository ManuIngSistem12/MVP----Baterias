package autobaterias.demo.dtos.autenticacion;

public record LoginRespuestaDto(String token, String tipo, long expiraEnSegundos) {
}
