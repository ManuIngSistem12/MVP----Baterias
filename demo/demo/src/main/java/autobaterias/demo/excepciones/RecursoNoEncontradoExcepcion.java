package autobaterias.demo.excepciones;

import org.springframework.http.HttpStatus;

public class RecursoNoEncontradoExcepcion extends ExcepcionApi {

    public RecursoNoEncontradoExcepcion(String recurso, Object id) {
        super(HttpStatus.NOT_FOUND, "%s con id %s no existe".formatted(recurso, id));
    }

    public RecursoNoEncontradoExcepcion(String mensaje) {
        super(HttpStatus.NOT_FOUND, mensaje);
    }
}
