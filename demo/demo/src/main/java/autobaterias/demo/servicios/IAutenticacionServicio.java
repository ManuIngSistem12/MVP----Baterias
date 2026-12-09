package autobaterias.demo.servicios;

import autobaterias.demo.dtos.autenticacion.LoginRespuestaDto;
import autobaterias.demo.dtos.autenticacion.LoginSolicitudDto;

public interface IAutenticacionServicio {

    LoginRespuestaDto iniciarSesion(LoginSolicitudDto dto);
}
