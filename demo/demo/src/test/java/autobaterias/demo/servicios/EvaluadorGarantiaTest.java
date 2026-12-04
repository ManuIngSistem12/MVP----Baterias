package autobaterias.demo.servicios;

import static org.assertj.core.api.Assertions.assertThat;

import autobaterias.demo.dtos.garantia.EstadoGarantia;
import autobaterias.demo.dtos.garantia.ValidacionGarantiaRespuestaDto;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class EvaluadorGarantiaTest {

    private final EvaluadorGarantia evaluador = new EvaluadorGarantia();
    private final LocalDate limite = LocalDate.of(2025, 9, 15);

    @Test
    void solicitudAntesDelLimiteEsVigenteConDiasRestantes() {
        ValidacionGarantiaRespuestaDto resultado = evaluador.evaluar(limite, limite.minusDays(10));

        assertThat(resultado.estado()).isEqualTo(EstadoGarantia.VIGENTE);
        assertThat(resultado.diasRestantes()).isEqualTo(10);
        assertThat(resultado.diasTranscurridos()).isZero();
        assertThat(resultado.permitirOtorgar()).isTrue();
        assertThat(resultado.permitirExcepcion()).isFalse();
    }

    @Test
    void solicitudElMismoDiaDelLimiteSigueVigente() {
        ValidacionGarantiaRespuestaDto resultado = evaluador.evaluar(limite, limite);

        assertThat(resultado.estado()).isEqualTo(EstadoGarantia.VIGENTE);
        assertThat(resultado.diasRestantes()).isZero();
        assertThat(resultado.permitirOtorgar()).isTrue();
    }

    @Test
    void ejemploDelContratoVencidaHaceTresDiasNoPermiteOtorgar() {
        ValidacionGarantiaRespuestaDto resultado = evaluador.evaluar(limite, LocalDate.of(2025, 9, 18));

        assertThat(resultado.estado()).isEqualTo(EstadoGarantia.VENCIDA);
        assertThat(resultado.diasRestantes()).isZero();
        assertThat(resultado.diasTranscurridos()).isEqualTo(3);
        assertThat(resultado.permitirOtorgar()).isFalse();
        assertThat(resultado.permitirExcepcion()).isTrue();
    }

    @Test
    void unDiaVencidaPermiteExcepcion() {
        assertThat(evaluador.evaluar(limite, limite.plusDays(1)).permitirExcepcion()).isTrue();
    }

    @Test
    void ochoDiasVencidaTodaviaPermiteExcepcion() {
        ValidacionGarantiaRespuestaDto resultado = evaluador.evaluar(limite, limite.plusDays(8));

        assertThat(resultado.diasTranscurridos()).isEqualTo(8);
        assertThat(resultado.permitirExcepcion()).isTrue();
    }

    @Test
    void nueveDiasVencidaYaNoPermiteExcepcion() {
        ValidacionGarantiaRespuestaDto resultado = evaluador.evaluar(limite, limite.plusDays(9));

        assertThat(resultado.estado()).isEqualTo(EstadoGarantia.VENCIDA);
        assertThat(resultado.diasTranscurridos()).isEqualTo(9);
        assertThat(resultado.permitirExcepcion()).isFalse();
    }
}
