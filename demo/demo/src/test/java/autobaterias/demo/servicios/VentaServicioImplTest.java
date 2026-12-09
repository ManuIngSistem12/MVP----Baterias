package autobaterias.demo.servicios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import autobaterias.demo.dtos.venta.VentaHistorialDto;
import autobaterias.demo.dtos.venta.VentaRespuestaDto;
import autobaterias.demo.dtos.venta.VentaSolicitudDto;
import autobaterias.demo.entidades.Bateria;
import autobaterias.demo.entidades.Cliente;
import autobaterias.demo.entidades.Marca;
import autobaterias.demo.entidades.Rol;
import autobaterias.demo.entidades.Usuario;
import autobaterias.demo.entidades.Venta;
import autobaterias.demo.excepciones.ConflictoExcepcion;
import autobaterias.demo.excepciones.RecursoNoEncontradoExcepcion;
import autobaterias.demo.excepciones.SolicitudInvalidaExcepcion;
import autobaterias.demo.mapeadores.BateriaMapeador;
import autobaterias.demo.mapeadores.VentaMapeador;
import autobaterias.demo.repositorios.IBateriaRepositorio;
import autobaterias.demo.repositorios.IClienteRepositorio;
import autobaterias.demo.repositorios.IVentaRepositorio;
import autobaterias.demo.seguridad.ResolutorUsuarioActual;
import autobaterias.demo.servicios.Impl.VentaServicioImpl;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class VentaServicioImplTest {

    private static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 4);

    @Mock
    private IVentaRepositorio ventaRepositorio;

    @Mock
    private IClienteRepositorio clienteRepositorio;

    @Mock
    private IBateriaRepositorio bateriaRepositorio;

    @Mock
    private ResolutorUsuarioActual resolutorUsuarioActual;

    private VentaServicioImpl ventaServicio;

    private final Usuario administradora = Usuario.builder().id(1).username("admin_central")
            .rol(Rol.builder().id(1).nombre("ADMINISTRADORA").build()).build();
    private final Cliente carlos = Cliente.builder().id(48).cedula("1002345678").nombreCompleto("Carlos Andrés Mendoza").build();

    @BeforeEach
    void configurar() {
        Clock reloj = Clock.fixed(ZonedDateTime.of(HOY.atTime(10, 45, 22, 123_000_000), ZONA).toInstant(), ZONA);
        ventaServicio = new VentaServicioImpl(ventaRepositorio, clienteRepositorio, bateriaRepositorio,
                resolutorUsuarioActual, new BateriaMapeador(), new VentaMapeador(), reloj);
    }

    private Bateria bateria(String codigo, int meses, boolean activa) {
        return Bateria.builder().id(12).codigo(codigo).modelo("Batería Alto Rendimiento 75Ah")
                .marca(Marca.builder().id(1).nombre("MAC").build()).precio(BigDecimal.ONE)
                .mesesGarantia(meses).existencias(1).activo(activa).build();
    }

    private void prepararVentaValida(int meses) {
        when(clienteRepositorio.findByCedula("1002345678")).thenReturn(Optional.of(carlos));
        when(bateriaRepositorio.findByCodigo("BAT-12V-75AH")).thenReturn(Optional.of(bateria("BAT-12V-75AH", meses, true)));
        when(bateriaRepositorio.descontarUnaExistencia(12)).thenReturn(1);
        when(resolutorUsuarioActual.resolver("admin_central")).thenReturn(administradora);
        when(ventaRepositorio.save(any(Venta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void registrarCalculaFechaLimiteConDoceMesesSegunCa01() {
        prepararVentaValida(12);

        VentaRespuestaDto respuesta = ventaServicio.registrar(
                new VentaSolicitudDto("1002345678", "bat-12v-75ah", LocalDate.of(2026, 3, 1)), "admin_central");

        assertThat(respuesta.fechaLimiteGarantia()).isEqualTo(LocalDate.of(2027, 3, 1));
        assertThat(respuesta.registradoPor()).isEqualTo("admin_central");
        assertThat(respuesta.fechaHoraRegistro()).isEqualTo(LocalDateTime.of(2026, 12, 4, 10, 45, 22));
        assertThat(respuesta.cliente().cedula()).isEqualTo("1002345678");
        assertThat(respuesta.bateria().codigo()).isEqualTo("BAT-12V-75AH");
    }

    @Test
    void registrarCalculaFechaLimiteConDieciochoMesesComoElContrato() {
        prepararVentaValida(18);

        VentaRespuestaDto respuesta = ventaServicio.registrar(
                new VentaSolicitudDto("1002345678", "BAT-12V-75AH", LocalDate.of(2024, 3, 15)), "admin_central");

        ArgumentCaptor<Venta> guardada = ArgumentCaptor.forClass(Venta.class);
        verify(ventaRepositorio).save(guardada.capture());
        assertThat(guardada.getValue().getFechaLimiteGarantia()).isEqualTo(LocalDate.of(2025, 9, 15));
        assertThat(respuesta.fechaVenta()).isEqualTo(LocalDate.of(2024, 3, 15));
    }

    @Test
    void registrarConFechaFuturaLanzaSolicitudInvalida() {
        assertThatThrownBy(() -> ventaServicio.registrar(
                new VentaSolicitudDto("1002345678", "BAT-12V-75AH", HOY.plusDays(1)), "admin_central"))
                .isInstanceOf(SolicitudInvalidaExcepcion.class)
                .extracting("estado").isEqualTo(HttpStatus.BAD_REQUEST);
        verify(ventaRepositorio, never()).save(any());
    }

    @Test
    void registrarConClienteInexistenteLanzaNoEncontrado() {
        when(clienteRepositorio.findByCedula("999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ventaServicio.registrar(
                new VentaSolicitudDto("999", "BAT-12V-75AH", HOY), "admin_central"))
                .isInstanceOf(RecursoNoEncontradoExcepcion.class)
                .hasMessage("No existe un cliente con la cédula '999'");
        verify(ventaRepositorio, never()).save(any());
    }

    @Test
    void registrarConBateriaInexistenteLanzaNoEncontrado() {
        when(clienteRepositorio.findByCedula("1002345678")).thenReturn(Optional.of(carlos));
        when(bateriaRepositorio.findByCodigo("NO-EXISTE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ventaServicio.registrar(
                new VentaSolicitudDto("1002345678", "no-existe", HOY), "admin_central"))
                .isInstanceOf(RecursoNoEncontradoExcepcion.class)
                .hasMessage("No existe una batería con el código 'NO-EXISTE'");
    }

    @Test
    void registrarConBateriaInactivaLanzaConflicto() {
        when(clienteRepositorio.findByCedula("1002345678")).thenReturn(Optional.of(carlos));
        when(bateriaRepositorio.findByCodigo("BAT-12V-75AH")).thenReturn(Optional.of(bateria("BAT-12V-75AH", 12, false)));

        assertThatThrownBy(() -> ventaServicio.registrar(
                new VentaSolicitudDto("1002345678", "BAT-12V-75AH", HOY), "admin_central"))
                .isInstanceOf(ConflictoExcepcion.class);
        verify(ventaRepositorio, never()).save(any());
        verify(bateriaRepositorio, never()).descontarUnaExistencia(any());
    }

    @Test
    void registrarDescuentaUnaExistenciaDeLaBateria() {
        prepararVentaValida(12);

        ventaServicio.registrar(new VentaSolicitudDto("1002345678", "BAT-12V-75AH", HOY), "admin_central");

        verify(bateriaRepositorio).descontarUnaExistencia(12);
        verify(ventaRepositorio).save(any(Venta.class));
    }

    @Test
    void registrarSinExistenciasLanzaConflictoYNoGuardaLaVenta() {
        when(clienteRepositorio.findByCedula("1002345678")).thenReturn(Optional.of(carlos));
        when(bateriaRepositorio.findByCodigo("BAT-12V-75AH")).thenReturn(Optional.of(bateria("BAT-12V-75AH", 12, true)));
        when(bateriaRepositorio.descontarUnaExistencia(12)).thenReturn(0);

        assertThatThrownBy(() -> ventaServicio.registrar(
                new VentaSolicitudDto("1002345678", "BAT-12V-75AH", HOY), "admin_central"))
                .isInstanceOf(ConflictoExcepcion.class)
                .hasMessage("La batería 'BAT-12V-75AH' no tiene existencias disponibles")
                .extracting("estado").isEqualTo(HttpStatus.CONFLICT);
        verify(ventaRepositorio, never()).save(any());
    }

    @Test
    void historialIndicaSiLaGarantiaSigueVigente() {
        Venta vigente = Venta.builder().id(1).cliente(carlos).bateria(bateria("BAT-A", 12, true)).usuario(administradora)
                .fechaVenta(LocalDate.of(2026, 1, 10)).fechaLimiteGarantia(HOY).build();
        Venta vencida = Venta.builder().id(2).cliente(carlos).bateria(bateria("BAT-B", 12, true)).usuario(administradora)
                .fechaVenta(LocalDate.of(2025, 1, 10)).fechaLimiteGarantia(HOY.minusDays(1)).build();
        when(ventaRepositorio.findByClienteCedulaOrderByFechaVentaDesc("1002345678")).thenReturn(List.of(vigente, vencida));

        List<VentaHistorialDto> historial = ventaServicio.historialPorCedula("1002345678");

        assertThat(historial).extracting(VentaHistorialDto::garantiaVigente).containsExactly(true, false);
        assertThat(historial.get(0).codigoBateria()).isEqualTo("BAT-A");
    }

    @Test
    void historialSinVentasLanzaNoEncontradoSegunCa06() {
        when(ventaRepositorio.findByClienteCedulaOrderByFechaVentaDesc("1002345678")).thenReturn(List.of());

        assertThatThrownBy(() -> ventaServicio.historialPorCedula("1002345678"))
                .isInstanceOf(RecursoNoEncontradoExcepcion.class)
                .hasMessage("No existen ventas asociadas a la cédula '1002345678'");
    }

    @Test
    void historialConCedulaVaciaLanzaSolicitudInvalida() {
        assertThatThrownBy(() -> ventaServicio.historialPorCedula("  "))
                .isInstanceOf(SolicitudInvalidaExcepcion.class);
    }
}
