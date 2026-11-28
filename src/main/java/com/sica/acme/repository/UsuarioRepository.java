package com.sica.acme.repository;

import com.sica.acme.infrastructure.database.ConnectionFactory;
import com.sica.acme.model.Rol;
import com.sica.acme.model.Usuario;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
public class UsuarioRepository {
    public Optional<Usuario> buscarPorEmail(String email)
            throws SQLException {
        String sql = """
                SELECT u.id, u.nombre, u.email, u.password,
                       u.esta_activo, u.empresa_id,
                       r.id AS rol_id, r.nombre_rol
                FROM usuarios u
                INNER JOIN roles r ON u.rol_id = r.id
                WHERE u.email = ?
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Rol rol = new Rol(
                            resultSet.getInt("rol_id"),
                            resultSet.getString("nombre_rol")
                    );
                    Usuario usuario = new Usuario(
                            resultSet.getInt("id"),
                            resultSet.getString("nombre"),
                            resultSet.getString("email"),
                            resultSet.getString("password"),
                            rol,
                            resultSet.getBoolean("esta_activo"),
                            (Integer) resultSet.getObject("empresa_id")
                    );
                    return Optional.of(usuario);
                }
            }
        }
        return Optional.empty();
    }
    public boolean existePorEmail(String email) throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM usuarios
                WHERE email = ?
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }
        return false;
    }
    public void crear(Usuario usuario) throws SQLException {
        String sql = """
                INSERT INTO usuarios (
                    nombre,
                    email,
                    password,
                    rol_id,
                    empresa_id,
                    esta_activo
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, usuario.getNombre());
            statement.setString(2, usuario.getEmail());
            statement.setString(3, usuario.getPassword());
            statement.setInt(4, usuario.getRol().getId());
            if (usuario.getEmpresaId() != null) {
                statement.setInt(5, usuario.getEmpresaId());
            } else {
                statement.setNull(5, java.sql.Types.INTEGER);
            }
            statement.setBoolean(6, usuario.isEstaActivo());
            statement.executeUpdate();
            try (ResultSet resultSet = statement.getGeneratedKeys()) {
                if (resultSet.next()) {
                    usuario.setId(resultSet.getInt(1));
                }
            }
        }
    }
}
