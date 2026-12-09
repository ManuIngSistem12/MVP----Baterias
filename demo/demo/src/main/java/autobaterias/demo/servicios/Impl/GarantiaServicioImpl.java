package autobaterias.demo.servicios.Impl;

import autobaterias.demo.dtos.garantia.EstadoGarantia;
import autobaterias.demo.dtos.garantia.EvaluarGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.ExcepcionGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.HistorialGarantiaDto;
import autobaterias.demo.dtos.garantia.RechazoGarantiaSolicitudDto;
import autobaterias.demo.dtos.garantia.SolicitudGarantiaRespuestaDto;
import autobaterias.demo.dtos.garantia.ValidacionGarantiaRespuestaDto;
import autobaterias.demo.entidades.ResultadoGarantia;
import autobaterias.demo.entidades.SolicitudGarantia;
import autobaterias.demo.entidades.Venta;
import autobaterias.demo.excepciones.ConflictoExcepcion;
import autobaterias.demo.excepciones.RecursoNoEncontradoExcepcion;
import autobaterias.demo.excepciones.SolicitudInvalidaExcepcion;
import autobaterias.demo.mapeadores.GarantiaMapeador;
import autobaterias.demo.repositorios.ISolicitudGarantiaRepositorio;
import autobaterias.demo.repositorios.IVentaRepositorio;
import autobaterias.demo.seguridad.ResolutorUsuarioActual;
import autobaterias.demo.servicios.EvaluadorGarantia;
import autobaterias.demo.servicios.IGarantiaServicio;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GarantiaServicioImpl implements IGarantiaServicio {

    private static final String RECURSO_VENTA = "Venta";

    private final IVentaRepositorio ventaRepositorio;
    private final ISolicitudGarantiaRepositorio solicitudGarantiaRepositorio;
    private final ResolutorUsuarioActual resolutorUsuarioActual;
    private final EvaluadorGarantia evaluadorGarantia;
    private final GarantiaMapeador garantiaMapeador;
    private final Clock reloj;

    @Override
    @Transactional
    public ValidacionGarantiaRespuestaDto validar(EvaluarGarantiaSolicitudDto dto, String usernameResponsable) {
        Venta venta = obtenerVenta(dto.ventaId());
        validarFechaSolicitud(venta, dto.fechaSolicitud());
        ValidacionGarantiaRespuestaDto evaluacion = evaluadorGarantia.evaluar(venta.getFechaLimiteGarantia(), dto.fechaSolicitud());
        boolean fueraDeExcepcion = evaluacion.estado() == EstadoGarantia.VENCIDA && !evaluacion.permitirExcepcion();
        if (fueraDeExcepcion && !yaRechazadaEnFecha(venta, dto.fechaSolicitud()) && !yaOtorgada(venta)) {
            guardar(venta, ResultadoGarantia.RECHAZADA, motivoVencimiento(evaluacion.diasTranscurridos()),
                    dto.fechaSolicitud(), evaluacion.diasTranscurridos(), usernameResponsable);
        }
        return evaluacion;
    }

    @Override
    @Transactional
    public SolicitudGarantiaRespuestaDto otorgar(EvaluarGarantiaSolicitudDto dto, String usernameResponsable) {
        Venta venta = obtenerVenta(dto.ventaId());
        validarFechaSolicitud(venta, dto.fechaSolicitud());
        ValidacionGarantiaRespuestaDto evaluacion = evaluadorGarantia.evaluar(venta.getFechaLimiteGarantia(), dto.fechaSolicitud());
        if (evaluacion.estado() == EstadoGarantia.VENCIDA) {
            throw new SolicitudInvalidaExcepcion("La garantía está vencida hace %d días y no puede otorgarse de forma ordinaria"
                    .formatted(evaluacion.diasTranscurridos()));
        }
        verificarNoOtorgada(venta);
        return garantiaMapeador.aRespuesta(guardar(venta, ResultadoGarantia.OTORGADA, null,
                dto.fechaSolicitud(), 0, usernameResponsable));
    }

    @Override
    @Transactional
    public SolicitudGarantiaRespuestaDto registrarExcepcion(ExcepcionGarantiaSolicitudDto dto, String usernameResponsable) {
        Venta venta = obtenerVenta(dto.ventaId());
        LocalDate fechaSolicitud = fechaOHoy(dto.fechaSolicitud());
        validarFechaSolicitud(venta, fechaSolicitud);
        ValidacionGarantiaRespuestaDto evaluacion = evaluadorGarantia.evaluar(venta.getFechaLimiteGarantia(), fechaSolicitud);
        if (evaluacion.estado() == EstadoGarantia.VIGENTE) {
            throw new SolicitudInvalidaExcepcion("La garantía está vigente; debe otorgarse de forma ordinaria");
        }
        if (!evaluacion.permitirExcepcion()) {
            throw new SolicitudInvalidaExcepcion(("La garantía no califica para excepción: lleva %d días vencida "
                    + "y solo se admite entre 1 y %d días").formatted(evaluacion.diasTranscurridos(), EvaluadorGarantia.DIAS_MAXIMOS_EXCEPCION));
        }
        verificarNoOtorgada(venta);
        return garantiaMapeador.aRespuesta(guardar(venta, ResultadoGarantia.OTORGADA_POR_EXCEPCION, dto.observacion().trim(),
                fechaSolicitud, evaluacion.diasTranscurridos(), usernameResponsable));
    }

    @Override
    @Transactional
    public SolicitudGarantiaRespuestaDto rechazar(RechazoGarantiaSolicitudDto dto, String usernameResponsable) {
        Venta venta = obtenerVenta(dto.ventaId());
        LocalDate fechaSolicitud = fechaOHoy(dto.fechaSolicitud());
        validarFechaSolicitud(venta, fechaSolicitud);
        verificarNoOtorgada(venta);
        ValidacionGarantiaRespuestaDto evaluacion = evaluadorGarantia.evaluar(venta.getFechaLimiteGarantia(), fechaSolicitud);
        return garantiaMapeador.aRespuesta(guardar(venta, ResultadoGarantia.RECHAZADA, dto.motivo().trim(),
                fechaSolicitud, evaluacion.diasTranscurridos(), usernameResponsable));
    }

    @Override
    public List<HistorialGarantiaDto> historial(Integer ventaId) {
        List<SolicitudGarantia> solicitudes = ventaId == null
                ? solicitudGarantiaRepositorio.findAllByOrderByFechaHoraRegistroDesc()
                : solicitudGarantiaRepositorio.findByVentaIdOrderByFechaHoraRegistroDesc(ventaId);
        return solicitudes.stream()
                .map(garantiaMapeador::aHistorial)
                .toList();
    }

    private Venta obtenerVenta(Integer ventaId) {
        return ventaRepositorio.findById(ventaId)
                .orElseThrow(() -> new RecursoNoEncontradoExcepcion(RECURSO_VENTA, ventaId));
    }

    private void validarFechaSolicitud(Venta venta, LocalDate fechaSolicitud) {
        if (fechaSolicitud.isBefore(venta.getFechaVenta())) {
            throw new SolicitudInvalidaExcepcion("La fecha de solicitud no puede ser anterior a la fecha de venta (%s)"
                    .formatted(venta.getFechaVenta()));
        }
        LocalDate hoy = LocalDate.now(reloj);
        if (fechaSolicitud.isAfter(hoy)) {
            throw new SolicitudInvalidaExcepcion("La fecha de solicitud no puede ser posterior a la fecha actual (%s)".formatted(hoy));
        }
    }

    private LocalDate fechaOHoy(LocalDate fecha) {
        return fecha != null ? fecha : LocalDate.now(reloj);
    }

    private boolean yaOtorgada(Venta venta) {
        return solicitudGarantiaRepositorio.existsByVentaIdAndResultadoIn(
                venta.getId(), EnumSet.of(ResultadoGarantia.OTORGADA, ResultadoGarantia.OTORGADA_POR_EXCEPCION));
    }

    private boolean yaRechazadaEnFecha(Venta venta, LocalDate fechaSolicitud) {
        return solicitudGarantiaRepositorio.existsByVentaIdAndResultadoAndFechaSolicitud(
                venta.getId(), ResultadoGarantia.RECHAZADA, fechaSolicitud);
    }

    private void verificarNoOtorgada(Venta venta) {
        if (yaOtorgada(venta)) {
            throw new ConflictoExcepcion("La garantía de la venta %d ya fue otorgada".formatted(venta.getId()));
        }
    }

    private String motivoVencimiento(long diasTranscurridos) {
        return "Garantía vencida hace %d días; supera el máximo de %d días para excepción"
                .formatted(diasTranscurridos, EvaluadorGarantia.DIAS_MAXIMOS_EXCEPCION);
    }

    private SolicitudGarantia guardar(Venta venta, ResultadoGarantia resultado, String motivo, LocalDate fechaSolicitud,
                                      long diasVencimiento, String usernameResponsable) {
        return solicitudGarantiaRepositorio.save(SolicitudGarantia.builder()
                .venta(venta)
                .resultado(resultado)
                .motivoRechazo(motivo)
                .fechaSolicitud(fechaSolicitud)
                .diasVencimiento((int) diasVencimiento)
                .fechaHoraRegistro(LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS))
                .usuario(resolutorUsuarioActual.resolver(usernameResponsable))
                .build());
    }
}
