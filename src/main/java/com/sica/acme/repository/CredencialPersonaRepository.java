package com.sica.acme.repository;

import com.sica.acme.infrastructure.database.ConnectionFactory;
import com.sica.acme.model.Persona;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class CredencialPersonaRepository {

    public void guardar(int personaId, String tokenHash)
            throws SQLException {

        String sql = """
                INSERT INTO credenciales_persona
                    (persona_id, token_hash, activo)
                VALUES (?, ?, TRUE)
                ON DUPLICATE KEY UPDATE
                    token_hash = VALUES(token_hash),
                    fecha_generacion = CURRENT_TIMESTAMP,
                    activo = TRUE
                """;

        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, personaId);
            statement.setString(2, tokenHash);

            statement.executeUpdate();
        }
    }

    public Optional<Persona> buscarPersonaPorTokenHash(String tokenHash)
            throws SQLException {

        String sql = """
                SELECT p.id, p.nombre, p.documento_identidad,
                       p.empresa_id, p.tipo_persona,
                       p.estado_acceso_id, p.url_foto
                FROM credenciales_persona cp
                INNER JOIN personas p
                    ON cp.persona_id = p.id
                WHERE cp.token_hash = ?
                  AND cp.activo = TRUE
                """;

        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, tokenHash);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    int empresaId = resultSet.getInt("empresa_id");

                    Integer empresa = resultSet.wasNull()
                            ? null
                            : empresaId;

                    Persona persona = new Persona(
                            resultSet.getInt("id"),
                            resultSet.getString("nombre"),
                            resultSet.getString("documento_identidad"),
                            empresa,
                            resultSet.getString("tipo_persona"),
                            resultSet.getInt("estado_acceso_id"),
                            resultSet.getString("url_foto")
                    );

                    return Optional.of(persona);
                }
            }
        }

        return Optional.empty();
    }
}
