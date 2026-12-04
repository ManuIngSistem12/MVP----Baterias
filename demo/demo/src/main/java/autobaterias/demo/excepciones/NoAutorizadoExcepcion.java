package autobaterias.demo.excepciones;

import org.springframework.http.HttpStatus;

public class NoAutorizadoExcepcion extends ExcepcionApi {

    public NoAutorizadoExcepcion(String mensaje) {
        super(HttpStatus.UNAUTHORIZED, mensaje);
    }
}
