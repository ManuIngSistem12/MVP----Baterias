package autobaterias.demo.controladores;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import autobaterias.demo.entidades.Bateria;
import autobaterias.demo.entidades.Cliente;
import autobaterias.demo.entidades.Rol;
import autobaterias.demo.entidades.SolicitudGarantia;
import autobaterias.demo.entidades.Usuario;
import autobaterias.demo.entidades.Venta;
import autobaterias.demo.excepciones.ManejadorGlobalExcepciones;
import autobaterias.demo.mapeadores.GarantiaMapeador;
import autobaterias.demo.repositorios.ISolicitudGarantiaRepositorio;
import autobaterias.demo.repositorios.IVentaRepositorio;
import autobaterias.demo.seguridad.ResolutorUsuarioActual;
import autobaterias.demo.servicios.EvaluadorGarantia;
import autobaterias.demo.servicios.Impl.GarantiaServicioImpl;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class GarantiaControladorMockMvcTest {

    private static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 4);
    private static final Principal ADMINISTRADORA = () -> "admin_central";

    @Mock
    private IVentaRepositorio ventaRepositorio;

    @Mock
    private ISolicitudGarantiaRepositorio solicitudGarantiaRepositorio;

    @Mock
    private ResolutorUsuarioActual resolutorUsuarioActual;

    private LocalValidatorFactoryBean validador;
    private MockMvc mockMvc;

    private final Usuario administradora = Usuario.builder().id(1).username("admin_central")
            .rol(Rol.builder().id(1).nombre("ADMINISTRADORA").build()).build();
    private final Venta ventaVencidaHaceCincoDias = Venta.builder().id(302)
            .cliente(Cliente.builder().id(48).cedula("1002345678").build())
            .bateria(Bateria.builder().id(12).codigo("BAT-12V-75AH").modelo("Alto Rendimiento").mesesGarantia(12).build())
            .usuario(administradora)
            .fechaVenta(HOY.minusYears(1).minusDays(5))
            .fechaLimiteGarantia(HOY.minusDays(5))
            .build();

    @BeforeEach
    void configurar() {
        validador = new LocalValidatorFactoryBean();
        validador.afterPropertiesSet();
        Clock reloj = Clock.fixed(ZonedDateTime.of(HOY.atTime(14, 20, 10), ZONA).toInstant(), ZONA);
        GarantiaControlador controlador = new GarantiaControlador(new GarantiaServicioImpl(ventaRepositorio,
                solicitudGarantiaRepositorio, resolutorUsuarioActual, new EvaluadorGarantia(), new GarantiaMapeador(), reloj));
        mockMvc = MockMvcBuilders.standaloneSetup(controlador)
                .setControllerAdvice(new ManejadorGlobalExcepciones())
                .setValidator(validador)
                .setMessageConverters(new JacksonJsonHttpMessageConverter())
                .build();
    }

    @AfterEach
    void cerrar() {
        validador.close();
    }

    @Test
    void validarDevuelveElContratoDeVigencia() throws Exception {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(ventaVencidaHaceCincoDias));

        mockMvc.perform(post("/garantias/validar").principal(ADMINISTRADORA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ventaId\":302,\"fechaSolicitud\":\"2026-12-02\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("VENCIDA"))
                .andExpect(jsonPath("$.diasRestantes").value(0))
                .andExpect(jsonPath("$.diasTranscurridos").value(3))
                .andExpect(jsonPath("$.permitirOtorgar").value(false))
                .andExpect(jsonPath("$.permitirExcepcion").value(true));
    }

    @Test
    void excepcionConCincoDiasResponde201ConResponsable() throws Exception {
        when(ventaRepositorio.findById(302)).thenReturn(Optional.of(ventaVencidaHaceCincoDias));
        when(resolutorUsuarioActual.resolver("admin_central")).thenReturn(administradora);
        when(solicitudGarantiaRepositorio.save(any(SolicitudGarantia.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        mockMvc.perform(post("/garantias/excepciones").principal(ADMINISTRADORA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ventaId\":302,\"observacion\":\"Cliente VIP. Falla comprobada.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resultado").value("OTORGADA_POR_EXCEPCION"))
                .andExpect(jsonPath("$.diasVencimiento").value(5))
                .andExpect(jsonPath("$.autorizadoPor").value("admin_central"))
                .andExpect(jsonPath("$.fechaHoraRegistro").value("2026-12-04T14:20:10"));
    }

    @Test
    void excepcionSinObservacionNoSeGuardaEIndicaElDatoFaltanteSegunCa05() throws Exception {
        mockMvc.perform(post("/garantias/excepciones").principal(ADMINISTRADORA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ventaId\":302}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400))
                .andExpect(jsonPath("$.mensaje", startsWith("observacion: ")))
                .andExpect(jsonPath("$.mensaje", not(containsString("ventaId"))));
        verify(solicitudGarantiaRepositorio, never()).save(any());
    }

    @Test
    void validarSinVentaIdNiFechaResponde400() throws Exception {
        mockMvc.perform(post("/garantias/validar").principal(ADMINISTRADORA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("fechaSolicitud: ")))
                .andExpect(jsonPath("$.mensaje", containsString("ventaId: ")));
    }
}
