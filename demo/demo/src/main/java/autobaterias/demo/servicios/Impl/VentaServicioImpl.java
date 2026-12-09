package autobaterias.demo.servicios.Impl;

import autobaterias.demo.dtos.venta.VentaHistorialDto;
import autobaterias.demo.dtos.venta.VentaRespuestaDto;
import autobaterias.demo.dtos.venta.VentaSolicitudDto;
import autobaterias.demo.entidades.Bateria;
import autobaterias.demo.entidades.Cliente;
import autobaterias.demo.entidades.Venta;
import autobaterias.demo.excepciones.ConflictoExcepcion;
import autobaterias.demo.excepciones.RecursoNoEncontradoExcepcion;
import autobaterias.demo.excepciones.SolicitudInvalidaExcepcion;
import autobaterias.demo.mapeadores.BateriaMapeador;
import autobaterias.demo.mapeadores.VentaMapeador;
import autobaterias.demo.repositorios.IBateriaRepositorio;
import autobaterias.demo.repositorios.IClienteRepositorio;
import autobaterias.demo.repositorios.IVentaRepositorio;
import autobaterias.demo.seguridad.ResolutorUsuarioActual;
import autobaterias.demo.servicios.IVentaServicio;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VentaServicioImpl implements IVentaServicio {

    private static final String RECURSO = "Venta";

    private final IVentaRepositorio ventaRepositorio;
    private final IClienteRepositorio clienteRepositorio;
    private final IBateriaRepositorio bateriaRepositorio;
    private final ResolutorUsuarioActual resolutorUsuarioActual;
    private final BateriaMapeador bateriaMapeador;
    private final VentaMapeador ventaMapeador;
    private final Clock reloj;

    @Override
    @Transactional
    public VentaRespuestaDto registrar(VentaSolicitudDto dto, String usernameResponsable) {
        LocalDate hoy = LocalDate.now(reloj);
        if (dto.fechaVenta().isAfter(hoy)) {
            throw new SolicitudInvalidaExcepcion("La fecha de venta no puede ser posterior a la fecha actual (%s)".formatted(hoy));
        }
        Cliente cliente = obtenerCliente(dto.cedulaCliente());
        Bateria bateria = obtenerBateria(dto.codigoBateria());
        descontarExistencia(bateria);
        Venta venta = Venta.builder()
                .cliente(cliente)
                .bateria(bateria)
                .usuario(resolutorUsuarioActual.resolver(usernameResponsable))
                .fechaVenta(dto.fechaVenta())
                .fechaLimiteGarantia(dto.fechaVenta().plusMonths(bateria.getMesesGarantia()))
                .fechaHoraRegistro(LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS))
                .build();
        return ventaMapeador.aRespuesta(ventaRepositorio.save(venta));
    }

    @Override
    public List<VentaHistorialDto> historialPorCedula(String cedula) {
        if (cedula == null || cedula.isBlank()) {
            throw new SolicitudInvalidaExcepcion("El parámetro 'cedula' es obligatorio");
        }
        List<Venta> ventas = ventaRepositorio.findByClienteCedulaOrderByFechaVentaDesc(cedula.trim());
        if (ventas.isEmpty()) {
            throw new RecursoNoEncontradoExcepcion("No existen ventas asociadas a la cédula '%s'".formatted(cedula.trim()));
        }
        LocalDate hoy = LocalDate.now(reloj);
        return ventas.stream()
                .map(venta -> ventaMapeador.aHistorial(venta, hoy))
                .toList();
    }

    @Override
    public VentaRespuestaDto buscarPorId(Integer id) {
        return ventaRepositorio.findById(id)
                .map(ventaMapeador::aRespuesta)
                .orElseThrow(() -> new RecursoNoEncontradoExcepcion(RECURSO, id));
    }

    private Cliente obtenerCliente(String cedula) {
        return clienteRepositorio.findByCedula(cedula.trim())
                .orElseThrow(() -> new RecursoNoEncontradoExcepcion("No existe un cliente con la cédula '%s'".formatted(cedula.trim())));
    }

    private Bateria obtenerBateria(String codigo) {
        String codigoNormalizado = bateriaMapeador.normalizarCodigo(codigo);
        Bateria bateria = bateriaRepositorio.findByCodigo(codigoNormalizado)
                .orElseThrow(() -> new RecursoNoEncontradoExcepcion("No existe una batería con el código '%s'".formatted(codigoNormalizado)));
        if (!bateria.getActivo()) {
            throw new ConflictoExcepcion("La batería '%s' está inactiva y no puede venderse".formatted(codigoNormalizado));
        }
        return bateria;
    }

    private void descontarExistencia(Bateria bateria) {
        if (bateriaRepositorio.descontarUnaExistencia(bateria.getId()) == 0) {
            throw new ConflictoExcepcion("La batería '%s' no tiene existencias disponibles".formatted(bateria.getCodigo()));
        }
    }
}
