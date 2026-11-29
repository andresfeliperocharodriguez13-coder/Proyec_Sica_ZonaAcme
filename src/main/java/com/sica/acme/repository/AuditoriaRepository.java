package com.sica.acme.repository;

import com.sica.acme.infrastructure.database.ConnectionFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

public class AuditoriaRepository {
    public void registrar(
            Integer usuarioId,
            String accion,
            String tablaAfectada,
            Integer registroId,
            String detalles) throws SQLException {

        String sql = """
                INSERT INTO bitacora_auditoria
                (usuario_id, accion_realizada, tabla_afectada,
                 registro_id_afectado, detalles)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection conexion = ConnectionFactory.getConnection();
             PreparedStatement statement =
                     conexion.prepareStatement(sql)) {

            if (usuarioId == null) {
                statement.setNull(1, Types.INTEGER);
            } else {
                statement.setInt(1, usuarioId);
            }

            statement.setString(2, accion);
            statement.setString(3, tablaAfectada);

            if (registroId == null) {
                statement.setNull(4, Types.INTEGER);
            } else {
                statement.setInt(4, registroId);
            }

            statement.setString(5, detalles);

            statement.executeUpdate();
        }
    }
}
