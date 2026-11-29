package com.sica.acme.service;

import com.sica.acme.model.Usuario;
import com.sica.acme.repository.AuditoriaRepository;

import java.sql.SQLException;
import java.util.Objects;

public class AuditoriaService {
    private final AuditoriaRepository auditoriaRepository;

    public AuditoriaService(AuditoriaRepository auditoriaRepository) {
        this.auditoriaRepository =
                Objects.requireNonNull(auditoriaRepository);
    }

    public void registrarAccion(
            Usuario usuario,
            String accion,
            String tablaAfectada,
            Integer registroId,
            String detalles) throws SQLException {

        Integer usuarioId = usuario != null
                ? usuario.getId()
                : null;

        auditoriaRepository.registrar(
                usuarioId,
                accion,
                tablaAfectada,
                registroId,
                detalles
        );
    }
}
