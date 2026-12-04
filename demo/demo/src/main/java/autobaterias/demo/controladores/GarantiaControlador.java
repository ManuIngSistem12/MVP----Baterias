package autobaterias.demo.controladores;

import autobaterias.demo.dtos.garantia.EvaluarGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.ExcepcionGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.HistorialGarantiaDto;
import autobaterias.demo.dtos.garantia.RechazoGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.SolicitudGarantiaRespuestaDto;
import autobaterias.demo.dtos.garantia.ValidacionGarantiaRespuestaDto;
import autobaterias.demo.servicios.IGarantiaServicio;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/garantias")
@RequiredArgsConstructor
public class GarantiaControlador {

    private final IGarantiaServicio garantiaServicio;

    @PostMapping("/validar")
    public ResponseEntity<ValidacionGarantiaRespuestaDto> validar(@Valid @RequestBody EvaluarGarantiaSolicitudDto dto, Principal usuario) {
        return ResponseEntity.ok(garantiaServicio.validar(dto, usuario.getName()));
    }

    @PostMapping("/otorgar")
    public ResponseEntity<SolicitudGarantiaRespuestaDto> otorgar(@Valid @RequestBody EvaluarGarantiaSolicitudDto dto, Principal usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(garantiaServicio.otorgar(dto, usuario.getName()));
    }

    @PostMapping("/excepciones")
    public ResponseEntity<SolicitudGarantiaRespuestaDto> registrarExcepcion(@Valid @RequestBody ExcepcionGarantiaSolicitudDto dto, Principal usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(garantiaServicio.registrarExcepcion(dto, usuario.getName()));
    }

    @PostMapping("/rechazos")
    public ResponseEntity<SolicitudGarantiaRespuestaDto> rechazar(@Valid @RequestBody RechazoGarantiaSolicitudDto dto, Principal usuario) {
        return ResponseEntity.status(HttpStatus.CREATED).body(garantiaServicio.rechazar(dto, usuario.getName()));
    }

    @GetMapping
    public ResponseEntity<List<HistorialGarantiaDto>> historial(@RequestParam(required = false) Integer ventaId) {
        return ResponseEntity.ok(garantiaServicio.historial(ventaId));
    }
}
