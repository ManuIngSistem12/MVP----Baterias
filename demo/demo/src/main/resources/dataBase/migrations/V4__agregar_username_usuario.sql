alter table usuario add column username varchar(100);

update usuario set username = correo where username is null;

alter table usuario alter column username set not null;

alter table usuario add constraint usuario_username_key unique (username);
