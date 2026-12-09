package autobaterias.demo.dtos.garantia;

public record ValidacionGarantiaRespuestaDto(
        EstadoGarantia estado,
        long diasRestantes,
        long diasTranscurridos,
        boolean permitirOtorgar,
        boolean permitirExcepcion
) {
}
