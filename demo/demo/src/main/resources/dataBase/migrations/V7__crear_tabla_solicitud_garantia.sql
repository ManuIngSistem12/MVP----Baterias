create table solicitud_garantia (
    id                  serial       primary key,
    venta_id            int          not null references venta (id),
    resultado           varchar(30)  not null,
    motivo_rechazo      varchar(500),
    fecha_solicitud     date         not null,
    dias_vencimiento    int          not null default 0,
    fecha_hora_registro timestamp    not null,
    usuario_id          int          not null references usuario (id),
    constraint solicitud_garantia_resultado_check
        check (resultado in ('OTORGADA', 'OTORGADA_POR_EXCEPCION', 'RECHAZADA')),
    constraint solicitud_garantia_dias_check check (dias_vencimiento >= 0)
);

create index idx_solicitud_garantia_venta_id on solicitud_garantia (venta_id);
create index idx_solicitud_garantia_usuario_id on solicitud_garantia (usuario_id);
