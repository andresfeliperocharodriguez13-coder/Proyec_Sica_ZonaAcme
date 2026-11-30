package com.sica.acme.repository;

import com.sica.acme.infrastructure.database.ConnectionFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class PersonaRostroRepository {

    /**
     * Registra o actualiza la ruta del modelo facial
     * asociado a una persona.
     */
    public void registrarRostro(
            int personaId,
            String rutaModelo) throws SQLException {

        String sql = """
                INSERT INTO personas_rostros
                    (persona_id, ruta_modelo)
                VALUES (?, ?)
                ON DUPLICATE KEY UPDATE
                    ruta_modelo = ?
                """;

        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, personaId);
            statement.setString(2, rutaModelo);
            statement.setString(3, rutaModelo);

            statement.executeUpdate();
        }
    }

    /**
     * Busca la ruta del modelo facial de una persona.
     */
    public Optional<String> buscarRutaModelo(
            int personaId) throws SQLException {

        String sql = """
                SELECT ruta_modelo
                FROM personas_rostros
                WHERE persona_id = ?
                """;

        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, personaId);

            try (ResultSet resultado = statement.executeQuery()) {

                if (resultado.next()) {
                    return Optional.of(
                            resultado.getString("ruta_modelo")
                    );
                }
            }
        }

        return Optional.empty();
    }

    /**
     * Comprueba si una persona tiene un rostro registrado.
     */
    public boolean tieneRostroRegistrado(
            int personaId) throws SQLException {

        return buscarRutaModelo(personaId).isPresent();
    }
}
