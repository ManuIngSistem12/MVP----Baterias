package autobaterias.demo.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "solicitud_garantia")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SolicitudGarantia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id", nullable = false, updatable = false)
    private Venta venta;

    @Enumerated(EnumType.STRING)
    @Column(name = "resultado", nullable = false, updatable = false, length = 30)
    private ResultadoGarantia resultado;

    @Column(name = "motivo_rechazo", updatable = false, length = 500)
    private String motivoRechazo;

    @Column(name = "fecha_solicitud", nullable = false, updatable = false)
    private LocalDate fechaSolicitud;

    @Column(name = "dias_vencimiento", nullable = false, updatable = false)
    private Integer diasVencimiento;

    @Column(name = "fecha_hora_registro", nullable = false, updatable = false)
    private LocalDateTime fechaHoraRegistro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    private Usuario usuario;
}
