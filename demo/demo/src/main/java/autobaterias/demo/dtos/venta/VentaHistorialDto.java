package autobaterias.demo.dtos.venta;

import java.time.LocalDate;

public record VentaHistorialDto(
        Integer id,
        String codigoBateria,
        String nombreBateria,
        LocalDate fechaVenta,
        LocalDate fechaLimiteGarantia,
        boolean garantiaVigente
) {
}
