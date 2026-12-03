-- Ejecutar con psql conectado como administrador a la base postgres.
-- Crea únicamente recursos nuevos del entorno local del Grupo 155.
-- Si ya existen, se detiene: no borra ni reemplaza bases o usuarios.
\set ON_ERROR_STOP on
CREATE ROLE turnos_155 LOGIN;
\password turnos_155
CREATE DATABASE turnos_155 OWNER turnos_155;
