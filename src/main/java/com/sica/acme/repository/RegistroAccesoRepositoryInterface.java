package com.sica.acme.repository;

import com.sica.acme.model.RegistroAcceso;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface RegistroAccesoRepositoryInterface {

    void registrar(RegistroAcceso registro) throws SQLException;

    Optional<RegistroAcceso> buscarUltimoMovimiento(
            int personaId) throws SQLException;

    List<RegistroAcceso> listarRecientes(
            int limite) throws SQLException;
}
