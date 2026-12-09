create table cliente (
    id              serial       primary key,
    cedula          varchar(15)  not null unique,
    nombre_completo varchar(150) not null,
    direccion       varchar(200) not null,
    correo          varchar(100) not null,
    telefono        varchar(20)  not null
);
