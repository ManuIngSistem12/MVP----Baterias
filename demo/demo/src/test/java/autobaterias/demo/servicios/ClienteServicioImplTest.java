package autobaterias.demo.servicios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import autobaterias.demo.dtos.cliente.ClienteRespuestaDto;
import autobaterias.demo.dtos.cliente.ClienteSolicitudDto;
import autobaterias.demo.entidades.Cliente;
import autobaterias.demo.excepciones.ConflictoExcepcion;
import autobaterias.demo.excepciones.RecursoNoEncontradoExcepcion;
import autobaterias.demo.mapeadores.ClienteMapeador;
import autobaterias.demo.repositorios.IClienteRepositorio;
import autobaterias.demo.servicios.Impl.ClienteServicioImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class ClienteServicioImplTest {

    @Mock
    private IClienteRepositorio clienteRepositorio;

    private ClienteServicioImpl clienteServicio;

    @BeforeEach
    void configurar() {
        clienteServicio = new ClienteServicioImpl(clienteRepositorio, new ClienteMapeador());
    }

    private ClienteSolicitudDto solicitud() {
        return new ClienteSolicitudDto(" 1002345678 ", "Carlos Andrés Mendoza", "Calle 45 # 23-10, Bogotá", "Carlos.Mendoza@Email.com", "+573001234567");
    }

    @Test
    void registrarGuardaElClienteNormalizado() {
        when(clienteRepositorio.existsByCedula("1002345678")).thenReturn(false);
        when(clienteRepositorio.save(any(Cliente.class))).thenAnswer(invocacion -> {
            Cliente cliente = invocacion.getArgument(0);
            cliente.setId(48);
            return cliente;
        });

        ClienteRespuestaDto respuesta = clienteServicio.registrar(solicitud());

        assertThat(respuesta.id()).isEqualTo(48);
        assertThat(respuesta.cedula()).isEqualTo("1002345678");
        assertThat(respuesta.correo()).isEqualTo("carlos.mendoza@email.com");
        assertThat(respuesta.telefono()).isEqualTo("+573001234567");
    }

    @Test
    void registrarConCedulaDuplicadaLanzaConflicto() {
        when(clienteRepositorio.existsByCedula("1002345678")).thenReturn(true);

        assertThatThrownBy(() -> clienteServicio.registrar(solicitud()))
                .isInstanceOf(ConflictoExcepcion.class)
                .hasMessage("Ya existe un cliente con la cédula '1002345678'")
                .extracting("estado").isEqualTo(HttpStatus.CONFLICT);
        verify(clienteRepositorio, never()).save(any());
    }

    @Test
    void buscarPorCedulaInexistenteLanzaNoEncontrado() {
        when(clienteRepositorio.findByCedula("999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> clienteServicio.buscarPorCedula("999"))
                .isInstanceOf(RecursoNoEncontradoExcepcion.class)
                .hasMessage("No existe un cliente con la cédula '999'");
    }
}
