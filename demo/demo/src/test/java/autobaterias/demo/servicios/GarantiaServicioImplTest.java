package autobaterias.demo.servicios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import autobaterias.demo.dtos.garantia.EstadoGarantia;
import autobaterias.demo.dtos.garantia.EvaluarGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.ExcepcionGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.RechazoGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.SolicitudGarantiaRespuestaDto;
import autobaterias.demo.dtos.garantia.ValidacionGarantiaRespuestaDto;
import autobaterias.demo.entidades.Bateria;
import autobaterias.demo.entidades.Cliente;
import autobaterias.demo.entidades.ResultadoGarantia;
import autobaterias.demo.entidades.Rol;
import autobaterias.demo.entidades.SolicitudGarantia;
import autobaterias.demo.entidades.Usuario;
import autobaterias.demo.entidades.Venta;
import autobaterias.demo.excepciones.ConflictoExcepcion;
import autobaterias.demo.excepciones.RecursoNoEncontradoExcepcion;
import autobaterias.demo.excepciones.SolicitudInvalidaExcepcion;
import autobaterias.demo.mapeadores.GarantiaMapeador;
import autobaterias.demo.repositorios.ISolicitudGarantiaRepositorio;
import autobaterias.demo.repositorios.IVentaRepositorio;
import autobaterias.demo.seguridad.ResolutorUsuarioActual;
import autobaterias.demo.servicios.Impl.GarantiaServicioImpl;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GarantiaServicioImplTest {

    private static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 4);
    private static final LocalDate LIMITE = LocalDate.of(2026, 11, 20);

    @Mock
    private IVentaRepositorio ventaRepositorio;

    @Mock
    private ISolicitudGarantiaRepositorio solicitudGarantiaRepositorio;

    @Mock
    private ResolutorUsuarioActual resolutorUsuarioActual;

    private GarantiaServicioImpl garantiaServicio;

    private final Usuario administradora = Usuario.builder().id(1).username("admin_central")
            .rol(Rol.builder().id(1).nombre("ADMINISTRADORA").build()).build();
    private final Venta venta = Venta.builder().id(302)
            .cliente(Cliente.builder().id(48).cedula("1002345678").build())
            .bateria(Bateria.builder().id(12).codigo("BAT-12V-75AH").modelo("Alto Rendimiento").mesesGarantia(12).build())
            .usuario(administradora)
            .fechaVenta(LIMITE.minusMonths(12))
            .fechaLimiteGarantia(LIMITE)
            .build();

    @BeforeEach
    void configurar() {
        Clock reloj = Clock.fixed(ZonedDateTime.of(HOY.atTime(14, 20, 10), ZONA).toInstant(), ZONA);
        garantiaServicio = new GarantiaServicioImpl(ventaRepositorio, solicitudGarantiaRepositorio, resolutorUsuarioActual,
                new EvaluadorGarantia(), new GarantiaMapeador(), reloj);
    }

    private void prepararGuardado() {
        when(resolutorUsuarioActual.resolver("admin_central")).thenReturn(administradora);
        when(solicitudGarantiaRepositorio.save(any(SolicitudGarantia.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void validarGarantiaVigenteMuestraDiasRestantesSinRegistrarSegunCa02() {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(venta));

        ValidacionGarantiaRespuestaDto respuesta = garantiaServicio.validar(new EvaluarGarantiaSolicitudDto(302, LIMITE.minusDays(5)), "admin_central");

        assertThat(respuesta.estado()).isEqualTo(EstadoGarantia.VIGENTE);
        assertThat(respuesta.diasRestantes()).isEqualTo(5);
        assertThat(respuesta.permitirOtorgar()).isTrue();
        verify(solicitudGarantiaRepositorio, never()).save(any());
    }

    @Test
    void validarGarantiaVencidaMasDeOchoDiasRegistraElRechazoSegunCa03() {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(venta));
        prepararGuardado();

        ValidacionGarantiaRespuestaDto respuesta = garantiaServicio.validar(new EvaluarGarantiaSolicitudDto(302, LIMITE.plusDays(12)), "admin_central");

        assertThat(respuesta.estado()).isEqualTo(EstadoGarantia.VENCIDA);
        assertThat(respuesta.diasTranscurridos()).isEqualTo(12);
        assertThat(respuesta.permitirExcepcion()).isFalse();
        ArgumentCaptor<SolicitudGarantia> guardada = ArgumentCaptor.forClass(SolicitudGarantia.class);
        verify(solicitudGarantiaRepositorio).save(guardada.capture());
        assertThat(guardada.getValue().getResultado()).isEqualTo(ResultadoGarantia.RECHAZADA);
        assertThat(guardada.getValue().getDiasVencimiento()).isEqualTo(12);
        assertThat(guardada.getValue().getMotivoRechazo()).contains("12 días");
        assertThat(venta.getFechaLimiteGarantia()).isEqualTo(LIMITE);
    }

    @Test
    void validarGarantiaVencidaDentroDelRangoDeExcepcionNoRegistraNada() {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(venta));

        ValidacionGarantiaRespuestaDto respuesta = garantiaServicio.validar(new EvaluarGarantiaSolicitudDto(302, LIMITE.plusDays(5)), "admin_central");

        assertThat(respuesta.permitirExcepcion()).isTrue();
        verify(solicitudGarantiaRepositorio, never()).save(any());
    }

    @Test
    void validarVentaInexistenteLanzaNoEncontrado() {
        when(ventaRepositorio.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> garantiaServicio.validar(new EvaluarGarantiaSolicitudDto(999, HOY), "admin_central"))
                .isInstanceOf(RecursoNoEncontradoExcepcion.class)
                .hasMessage("Venta con id 999 no existe");
    }

    @Test
    void validarConFechaAnteriorALaVentaLanzaSolicitudInvalida() {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(venta));

        assertThatThrownBy(() -> garantiaServicio.validar(new EvaluarGarantiaSolicitudDto(302, venta.getFechaVenta().minusDays(1)), "admin_central"))
                .isInstanceOf(SolicitudInvalidaExcepcion.class);
    }

    @Test
    void otorgarGarantiaVigenteRegistraOtorgadaConResponsable() {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(venta));
        prepararGuardado();

        SolicitudGarantiaRespuestaDto respuesta = garantiaServicio.otorgar(new EvaluarGarantiaSolicitudDto(302, LIMITE), "admin_central");

        assertThat(respuesta.resultado()).isEqualTo(ResultadoGarantia.OTORGADA);
        assertThat(respuesta.autorizadoPor()).isEqualTo("admin_central");
        assertThat(respuesta.ventaId()).isEqualTo(302);
        assertThat(respuesta.fechaHoraRegistro()).isEqualTo(HOY.atTime(14, 20, 10));
    }

    @Test
    void otorgarGarantiaVencidaLanzaSolicitudInvalida() {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(venta));

        assertThatThrownBy(() -> garantiaServicio.otorgar(new EvaluarGarantiaSolicitudDto(302, LIMITE.plusDays(1)), "admin_central"))
                .isInstanceOf(SolicitudInvalidaExcepcion.class);
        verify(solicitudGarantiaRepositorio, never()).save(any());
    }

    @Test
    void otorgarGarantiaYaOtorgadaLanzaConflicto() {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(venta));
        when(solicitudGarantiaRepositorio.existsByVentaIdAndResultadoIn(eq(302), anyCollection())).thenReturn(true);

        assertThatThrownBy(() -> garantiaServicio.otorgar(new EvaluarGarantiaSolicitudDto(302, LIMITE), "admin_central"))
                .isInstanceOf(ConflictoExcepcion.class)
                .hasMessage("La garantía de la venta 302 ya fue otorgada");
    }

    @Test
    void excepcionConCincoDiasDeVencimientoQuedaRegistradaSegunCa04() {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(venta));
        prepararGuardado();

        SolicitudGarantiaRespuestaDto respuesta = garantiaServicio.registrarExcepcion(
                new ExcepcionGarantiaSolicitudDto(302, " Cliente VIP. Falla comprobada. ", LIMITE.plusDays(5)), "admin_central");

        assertThat(respuesta.resultado()).isEqualTo(ResultadoGarantia.OTORGADA_POR_EXCEPCION);
        assertThat(respuesta.diasVencimiento()).isEqualTo(5);
        assertThat(respuesta.motivoRechazo()).isEqualTo("Cliente VIP. Falla comprobada.");
        assertThat(respuesta.autorizadoPor()).isEqualTo("admin_central");
    }

    @Test
    void excepcionSinFechaUsaLaFechaActual() {
        Venta vencidaHaceTresDias = Venta.builder().id(303).cliente(venta.getCliente()).bateria(venta.getBateria())
                .usuario(administradora).fechaVenta(HOY.minusYears(1)).fechaLimiteGarantia(HOY.minusDays(3)).build();
        when(ventaRepositorio.findById(303)).thenReturn(Optional.of(vencidaHaceTresDias));
        prepararGuardado();

        SolicitudGarantiaRespuestaDto respuesta = garantiaServicio.registrarExcepcion(
                new ExcepcionGarantiaSolicitudDto(303, "Retraso del centro de atención", null), "admin_central");

        assertThat(respuesta.fechaSolicitud()).isEqualTo(HOY);
        assertThat(respuesta.diasVencimiento()).isEqualTo(3);
    }

    @Test
    void excepcionConMasDeOchoDiasLanzaSolicitudInvalida() {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(venta));

        assertThatThrownBy(() -> garantiaServicio.registrarExcepcion(
                new ExcepcionGarantiaSolicitudDto(302, "Motivo", LIMITE.plusDays(9)), "admin_central"))
                .isInstanceOf(SolicitudInvalidaExcepcion.class)
                .hasMessageContaining("9 días");
        verify(solicitudGarantiaRepositorio, never()).save(any());
    }

    @Test
    void excepcionSobreGarantiaVigenteLanzaSolicitudInvalida() {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(venta));

        assertThatThrownBy(() -> garantiaServicio.registrarExcepcion(
                new ExcepcionGarantiaSolicitudDto(302, "Motivo", LIMITE), "admin_central"))
                .isInstanceOf(SolicitudInvalidaExcepcion.class)
                .hasMessage("La garantía está vigente; debe otorgarse de forma ordinaria");
    }

    @Test
    void rechazarRegistraElMotivoSegunA2() {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(venta));
        prepararGuardado();

        SolicitudGarantiaRespuestaDto respuesta = garantiaServicio.rechazar(
                new RechazoGarantiaSolicitudDto(302, "La administradora no autoriza la excepción", LIMITE.plusDays(4)), "admin_central");

        assertThat(respuesta.resultado()).isEqualTo(ResultadoGarantia.RECHAZADA);
        assertThat(respuesta.diasVencimiento()).isEqualTo(4);
        assertThat(respuesta.motivoRechazo()).isEqualTo("La administradora no autoriza la excepción");
    }
}
