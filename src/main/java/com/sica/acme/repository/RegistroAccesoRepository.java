package com.sica.acme.repository;

import com.sica.acme.infrastructure.database.ConnectionFactory;
import com.sica.acme.model.RegistroAcceso;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RegistroAccesoRepository
        implements RegistroAccesoRepositoryInterface {

    @Override
    public void registrar(RegistroAcceso registro)
            throws SQLException {

        String sql = """
                INSERT INTO registros_acceso (
                    persona_id,
                    usuario_guardia_id,
                    visita_id,
                    tipo_movimiento
                )
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, registro.getPersonaId());
            statement.setInt(2, registro.getUsuarioGuardiaId());

            if (registro.getVisitaId() == null) {
                statement.setNull(3, java.sql.Types.INTEGER);
            } else {
                statement.setInt(3, registro.getVisitaId());
            }

            statement.setString(4, registro.getTipoMovimiento());

            statement.executeUpdate();
        }
    }

    @Override
    public Optional<RegistroAcceso> buscarUltimoMovimiento(
            int personaId) throws SQLException {

        String sql = """
                SELECT id, persona_id, usuario_guardia_id,
                       visita_id, tipo_movimiento, fecha_hora
                FROM registros_acceso
                WHERE persona_id = ?
                ORDER BY fecha_hora DESC, id DESC
                LIMIT 1
                """;

        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, personaId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapearRegistro(resultSet));
                }
            }
        }

        return Optional.empty();
    }

    @Override
    public List<RegistroAcceso> listarRecientes(int limite)
            throws SQLException {

        List<RegistroAcceso> registros = new ArrayList<>();

        if (limite <= 0) {
            return registros;
        }

        String sql = """
                SELECT id, persona_id, usuario_guardia_id,
                       visita_id, tipo_movimiento, fecha_hora
                FROM registros_acceso
                ORDER BY fecha_hora DESC, id DESC
                LIMIT ?
                """;

        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, limite);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    registros.add(mapearRegistro(resultSet));
                }
            }
        }

        return registros;
    }

    private RegistroAcceso mapearRegistro(ResultSet resultSet)
            throws SQLException {

        int visitaId = resultSet.getInt("visita_id");

        Integer visita = resultSet.wasNull()
                ? null
                : visitaId;

        Timestamp fecha = resultSet.getTimestamp("fecha_hora");

        return new RegistroAcceso(
                resultSet.getInt("id"),
                resultSet.getInt("persona_id"),
                resultSet.getInt("usuario_guardia_id"),
                visita,
                resultSet.getString("tipo_movimiento"),
                fecha != null ? fecha.toLocalDateTime() : null
        );
    }
}
