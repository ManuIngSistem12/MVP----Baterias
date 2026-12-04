package autobaterias.demo.excepciones;

import org.springframework.http.HttpStatus;

public class SolicitudInvalidaExcepcion extends ExcepcionApi {

    public SolicitudInvalidaExcepcion(String mensaje) {
        super(HttpStatus.BAD_REQUEST, mensaje);
    }
}
