package autobaterias.demo.controladores;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import autobaterias.demo.entidades.Cliente;
import autobaterias.demo.excepciones.ManejadorGlobalExcepciones;
import autobaterias.demo.mapeadores.ClienteMapeador;
import autobaterias.demo.repositorios.IClienteRepositorio;
import autobaterias.demo.servicios.Impl.ClienteServicioImpl;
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
class ClienteControladorMockMvcTest {

    @Mock
    private IClienteRepositorio clienteRepositorio;

    private LocalValidatorFactoryBean validador;
    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        validador = new LocalValidatorFactoryBean();
        validador.afterPropertiesSet();
        ClienteControlador controlador = new ClienteControlador(new ClienteServicioImpl(clienteRepositorio, new ClienteMapeador()));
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
    void registrarClienteCompletoResponde201() throws Exception {
        when(clienteRepositorio.existsByCedula("1002345678")).thenReturn(false);
        when(clienteRepositorio.save(any(Cliente.class))).thenAnswer(invocacion -> {
            Cliente cliente = invocacion.getArgument(0);
            cliente.setId(48);
            return cliente;
        });

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cedula":"1002345678","nombreCompleto":"Carlos Andrés Mendoza","direccion":"Calle 45 # 23-10, Bogotá",
                                 "correo":"carlos.mendoza@email.com","telefono":"+573001234567"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(48))
                .andExpect(jsonPath("$.cedula").value("1002345678"))
                .andExpect(jsonPath("$.nombreCompleto").value("Carlos Andrés Mendoza"));
    }

    @Test
    void registrarClienteSinCorreoNiTelefonoResponde400IndicandoElDatoFaltante() throws Exception {
        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cedula":"1002345678","nombreCompleto":"Carlos Andrés Mendoza","direccion":"Calle 45 # 23-10, Bogotá"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400))
                .andExpect(jsonPath("$.mensaje", containsString("correo")))
                .andExpect(jsonPath("$.mensaje", containsString("telefono")))
                .andExpect(jsonPath("$.mensaje", not(containsString("cedula"))));
        verify(clienteRepositorio, never()).save(any());
    }

    @Test
    void registrarClienteConCorreoYTelefonoInvalidosResponde400() throws Exception {
        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cedula":"10A2","nombreCompleto":"Carlos","direccion":"Calle 1",
                                 "correo":"no-es-correo","telefono":"abc"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("cedula")))
                .andExpect(jsonPath("$.mensaje", containsString("correo")))
                .andExpect(jsonPath("$.mensaje", containsString("telefono")));
        verify(clienteRepositorio, never()).save(any());
    }

    @Test
    void registrarClienteConCedulaDuplicadaResponde409() throws Exception {
        when(clienteRepositorio.existsByCedula("1002345678")).thenReturn(true);

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cedula":"1002345678","nombreCompleto":"Otro","direccion":"Calle 2",
                                 "correo":"otro@email.com","telefono":"3001112233"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un cliente con la cédula '1002345678'"));
        verify(clienteRepositorio, never()).save(any());
    }

    @Test
    void buscarClientePorCedulaInexistenteResponde404() throws Exception {
        when(clienteRepositorio.findByCedula("555555")).thenReturn(Optional.empty());

        mockMvc.perform(get("/clientes/555555"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe un cliente con la cédula '555555'"));
    }
}
