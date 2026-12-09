package autobaterias.demo.repositorios;

import autobaterias.demo.entidades.ResultadoGarantia;
import autobaterias.demo.entidades.SolicitudGarantia;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ISolicitudGarantiaRepositorio extends JpaRepository<SolicitudGarantia, Integer> {

    @EntityGraph(attributePaths = {"venta", "usuario"})
    List<SolicitudGarantia> findAllByOrderByFechaHoraRegistroDesc();

    @EntityGraph(attributePaths = {"venta", "usuario"})
    List<SolicitudGarantia> findByVentaIdOrderByFechaHoraRegistroDesc(Integer ventaId);

    boolean existsByVentaIdAndResultadoIn(Integer ventaId, Collection<ResultadoGarantia> resultados);

    boolean existsByVentaIdAndResultadoAndFechaSolicitud(Integer ventaId, ResultadoGarantia resultado, LocalDate fechaSolicitud);
}
