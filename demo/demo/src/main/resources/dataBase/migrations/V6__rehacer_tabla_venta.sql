drop table detalle_venta;

drop table venta;

create table venta (
    id                    serial    primary key,
    cliente_id            int       not null references cliente (id),
    bateria_id            int       not null references bateria (id),
    usuario_id            int       not null references usuario (id),
    fecha_venta           date      not null,
    fecha_limite_garantia date      not null,
    fecha_hora_registro   timestamp not null,
    constraint venta_fecha_limite_check check (fecha_limite_garantia >= fecha_venta)
);

create index idx_venta_cliente_id on venta (cliente_id);
create index idx_venta_bateria_id on venta (bateria_id);
create index idx_venta_usuario_id on venta (usuario_id);

create function impedir_cambio_fechas_venta() returns trigger as $$
begin
    if new.fecha_venta <> old.fecha_venta or new.fecha_limite_garantia <> old.fecha_limite_garantia then
        raise exception 'La fecha de venta y la fecha límite de garantía no pueden modificarse';
    end if;
    return new;
end;
$$ language plpgsql;

create trigger trg_venta_fechas_inmutables
    before update on venta
    for each row
    execute function impedir_cambio_fechas_venta();
