package autobaterias.demo.controladores;

import autobaterias.demo.dtos.cliente.ClienteRespuestaDto;
import autobaterias.demo.dtos.cliente.ClienteSolicitudDto;
import autobaterias.demo.servicios.IClienteServicio;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteControlador {

    private final IClienteServicio clienteServicio;

    @GetMapping
    public ResponseEntity<List<ClienteRespuestaDto>> listarTodos() {
        return ResponseEntity.ok(clienteServicio.listarTodos());
    }

    @GetMapping("/{cedula}")
    public ResponseEntity<ClienteRespuestaDto> buscarPorCedula(@PathVariable String cedula) {
        return ResponseEntity.ok(clienteServicio.buscarPorCedula(cedula));
    }

    @PostMapping
    public ResponseEntity<ClienteRespuestaDto> registrar(@Valid @RequestBody ClienteSolicitudDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteServicio.registrar(dto));
    }
}
