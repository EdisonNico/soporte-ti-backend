-- La base de datos impide que exista más de un administrador
CREATE UNIQUE INDEX ux_un_solo_admin ON usuarios (rol) WHERE rol = 'ADMIN';
