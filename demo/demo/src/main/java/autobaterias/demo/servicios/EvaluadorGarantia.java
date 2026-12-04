package autobaterias.demo.servicios;

import autobaterias.demo.dtos.garantia.EstadoGarantia;
import autobaterias.demo.dtos.garantia.ValidacionGarantiaRespuestaDto;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

@Component
public class EvaluadorGarantia {

    public static final int DIAS_MAXIMOS_EXCEPCION = 8;

    public ValidacionGarantiaRespuestaDto evaluar(LocalDate fechaLimite, LocalDate fechaSolicitud) {
        if (!fechaSolicitud.isAfter(fechaLimite)) {
            long diasRestantes = ChronoUnit.DAYS.between(fechaSolicitud, fechaLimite);
            return new ValidacionGarantiaRespuestaDto(EstadoGarantia.VIGENTE, diasRestantes, 0, true, false);
        }
        long diasTranscurridos = ChronoUnit.DAYS.between(fechaLimite, fechaSolicitud);
        return new ValidacionGarantiaRespuestaDto(
                EstadoGarantia.VENCIDA, 0, diasTranscurridos, false, diasTranscurridos <= DIAS_MAXIMOS_EXCEPCION);
    }
}
