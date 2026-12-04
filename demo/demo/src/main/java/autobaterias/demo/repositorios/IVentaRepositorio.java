package autobaterias.demo.repositorios;

import autobaterias.demo.entidades.Venta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IVentaRepositorio extends JpaRepository<Venta, Integer> {

    @Override
    @EntityGraph(attributePaths = {"cliente", "bateria", "usuario"})
    Optional<Venta> findById(Integer id);

    @EntityGraph(attributePaths = {"cliente", "bateria", "usuario"})
    List<Venta> findByClienteCedulaOrderByFechaVentaDesc(String cedula);
}
