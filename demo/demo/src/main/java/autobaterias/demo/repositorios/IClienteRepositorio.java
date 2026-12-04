package autobaterias.demo.repositorios;

import autobaterias.demo.entidades.Cliente;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IClienteRepositorio extends JpaRepository<Cliente, Integer> {

    Optional<Cliente> findByCedula(String cedula);

    boolean existsByCedula(String cedula);
}
