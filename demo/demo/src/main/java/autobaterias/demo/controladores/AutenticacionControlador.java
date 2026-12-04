package autobaterias.demo.controladores;

import autobaterias.demo.dtos.autenticacion.LoginRespuestaDto;
import autobaterias.demo.dtos.autenticacion.LoginSolicitudDto;
import autobaterias.demo.servicios.IAutenticacionServicio;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AutenticacionControlador {

    private final IAutenticacionServicio autenticacionServicio;

    @PostMapping("/login")
    public ResponseEntity<LoginRespuestaDto> iniciarSesion(@Valid @RequestBody LoginSolicitudDto dto) {
        return ResponseEntity.ok(autenticacionServicio.iniciarSesion(dto));
    }
}
