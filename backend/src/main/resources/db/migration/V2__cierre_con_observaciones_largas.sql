CREATE OR REPLACE FUNCTION fn_cerrar_turnos_vencidos()
RETURNS bigint AS $$
DECLARE
    cerrados bigint;
    nota text := 'Cerrado automaticamente: no confirmado antes de la hora del turno';
BEGIN
    UPDATE turno SET estado='CANCELADO', observaciones=CASE WHEN COALESCE(observaciones,'')='' THEN nota
        ELSE left(observaciones,499-length(nota)) || E'\n' || nota END
    WHERE estado='PENDIENTE' AND fecha_hora_fin<now();
    GET DIAGNOSTICS cerrados=ROW_COUNT;
    RETURN cerrados;
END;
$$ LANGUAGE plpgsql;
