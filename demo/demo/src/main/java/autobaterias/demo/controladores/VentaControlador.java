package autobaterias.demo.controladores;

import autobaterias.demo.dtos.venta.VentaHistorialDto;
import autobaterias.demo.dtos.venta.VentaRespuestaDto;
import autobaterias.demo.dtos.venta.VentaSolicitudDto;
import autobaterias.demo.servicios.IVentaServicio;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ventas")
@RequiredArgsConstructor
public class VentaControlador {

    private final IVentaServicio ventaServicio;

    @PostMapping
    public ResponseEntity<VentaRespuestaDto> registrar(@Valid @RequestBody VentaSolicitudDto dto, Principal usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ventaServicio.registrar(dto, usuario.getName()));
    }

    @GetMapping
    public ResponseEntity<List<VentaHistorialDto>> historialPorCedula(@RequestParam String cedula) {
        return ResponseEntity.ok(ventaServicio.historialPorCedula(cedula));
    }

    @GetMapping("/{id}")
    public ResponseEntity<VentaRespuestaDto> buscarPorId(@PathVariable Integer id) {
        return ResponseEntity.ok(ventaServicio.buscarPorId(id));
    }
}
