package com.sica.acme.repository;

import com.sica.acme.model.Visita;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface VisitaRepositoryInterface {

    void crear(Visita visita) throws SQLException;

    List<Visita> listarTodos() throws SQLException;

    Optional<Visita> buscarPorId(int id) throws SQLException;

    Optional<Visita> buscarVisitaAprobadaPorPersonaYFecha(
            int personaId, LocalDate fecha) throws SQLException;

    Optional<Visita> buscarVisitaDentroPorPersona(
            int personaId) throws SQLException;

    boolean actualizar(Visita visita) throws SQLException;
}
