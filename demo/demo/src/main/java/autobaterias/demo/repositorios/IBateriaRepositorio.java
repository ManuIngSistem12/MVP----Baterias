package autobaterias.demo.repositorios;

import autobaterias.demo.entidades.Bateria;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IBateriaRepositorio extends JpaRepository<Bateria, Integer> {

    @Override
    @EntityGraph(attributePaths = "marca")
    List<Bateria> findAll();

    @Override
    @EntityGraph(attributePaths = "marca")
    Optional<Bateria> findById(Integer id);

    Optional<Bateria> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Integer id);

    boolean existsByMarcaId(Integer marcaId);

    /**
     * Descuenta una unidad de forma atómica solo si hay existencias, evitando sobreventa
     * cuando se registran ventas concurrentes de la misma batería.
     *
     * @return 1 si se descontó la unidad, 0 si la batería no tenía existencias
     */
    @Modifying(flushAutomatically = true)
    @Query("update Bateria b set b.existencias = b.existencias - 1 where b.id = :id and b.existencias > 0")
    int descontarUnaExistencia(@Param("id") Integer id);
}
