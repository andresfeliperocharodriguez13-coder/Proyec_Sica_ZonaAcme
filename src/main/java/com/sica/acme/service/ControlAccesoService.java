package com.sica.acme.service;

import com.sica.acme.model.Persona;
import com.sica.acme.model.RegistroAcceso;
import com.sica.acme.model.ResultadoAccesoQR;
import com.sica.acme.model.Usuario;
import com.sica.acme.model.Visita;

import com.sica.acme.repository.RegistroAccesoRepositoryInterface;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

public class ControlAccesoService {
    private final RegistroAccesoRepositoryInterface registroRepository;
    private final PermisoService permisoService;
    private final VisitaService visitaService;
    private final AuditoriaService auditoriaService;

    public ControlAccesoService(
            RegistroAccesoRepositoryInterface registroRepository,
            PermisoService permisoService,
            VisitaService visitaService,
            AuditoriaService auditoriaService) {

        this.registroRepository = Objects.requireNonNull(registroRepository);
        this.permisoService = Objects.requireNonNull(permisoService);
        this.visitaService = Objects.requireNonNull(visitaService);
        this.auditoriaService = Objects.requireNonNull(auditoriaService);
    }
    public String registrarMovimiento(
            ResultadoAccesoQR resultado,
            Usuario guardia) throws SQLException {

        verificarGuardia(guardia);

        if (resultado == null || resultado.getPersona() == null) {
            throw new IllegalArgumentException(
                    "Primero debes identificar a una persona."
            );
        }

        Persona persona = resultado.getPersona();

        if (persona.getEstadoAccesoId() != 1) {
            throw new SecurityException(
                    "La persona tiene prohibido el ingreso."
            );
        }

        if (resultado.esTrabajador()) {
            return registrarMovimientoTrabajador(persona, guardia);
        }

        if (resultado.esInvitado()) {
            return registrarMovimientoInvitado(resultado, guardia);
        }

        throw new SecurityException(
                "El tipo de persona no está autorizado."
        );
    }

    private String registrarMovimientoTrabajador(
            Persona persona,
            Usuario guardia) throws SQLException {

        Optional<RegistroAcceso> ultimoMovimiento =
                registroRepository.buscarUltimoMovimiento(persona.getId());

        String movimiento;

        if (ultimoMovimiento.isPresent()
                && "ENTRADA".equals(
                        ultimoMovimiento.get().getTipoMovimiento())) {

            movimiento = "SALIDA";
        } else {
            movimiento = "ENTRADA";
        }

        verificarPermisoMovimiento(guardia, movimiento);

        RegistroAcceso registro = new RegistroAcceso(
                0,
                persona.getId(),
                guardia.getId(),
                null,
                movimiento,
                null
        );

        registroRepository.registrar(registro);

        auditoriaService.registrarAccion(
                guardia,
                "Registrar " + movimiento.toLowerCase()
                        + " de trabajador",
                "registros_acceso",
                null,
                "Movimiento registrado para: " + persona.getNombre()
        );

        return "Se registró la " + movimiento.toLowerCase()
                + " del trabajador " + persona.getNombre() + ".";
    }

    private String registrarMovimientoInvitado(
            ResultadoAccesoQR resultado,
            Usuario guardia) throws SQLException {

        Visita visita = resultado.getVisita();

        if (visita == null) {
            throw new SecurityException(
                    "El invitado no tiene una visita válida."
            );
        }

        String movimiento;

        if (visita.getEstadoVisitaId() == 4) {
            movimiento = "ENTRADA";

            visitaService.registrarEntrada(visita.getId(), guardia);

        } else if (visita.getEstadoVisitaId() == 1) {
            movimiento = "SALIDA";

            visitaService.registrarSalida(visita.getId(), guardia);

        } else {
            throw new SecurityException(
                    "La visita no está aprobada o no permite este movimiento."
            );
        }

        RegistroAcceso registro = new RegistroAcceso(
                0,
                resultado.getPersona().getId(),
                guardia.getId(),
                visita.getId(),
                movimiento,
                null
        );

        registroRepository.registrar(registro);

        auditoriaService.registrarAccion(
                guardia,
                "Registrar " + movimiento.toLowerCase()
                        + " de invitado",
                "registros_acceso",
                null,
                "Movimiento registrado para: "
                        + resultado.getPersona().getNombre()
                        + ", visita ID: " + visita.getId()
        );

        return "Se registró la " + movimiento.toLowerCase()
                + " del invitado "
                + resultado.getPersona().getNombre() + ".";
    }

    private void verificarGuardia(Usuario guardia) {

        if (guardia == null || !guardia.isEstaActivo()) {
            throw new SecurityException(
                    "El usuario no está activo o no ha iniciado sesión."
            );
        }
    }

    private void verificarPermisoMovimiento(
            Usuario guardia,
            String movimiento) throws SQLException {

        String permiso = "ENTRADA".equals(movimiento)
                ? "registrar_entrada"
                : "registrar_salida";

        if (!permisoService.tienePermiso(guardia, permiso)) {
            throw new SecurityException(
                    "No tienes permiso para registrar este movimiento."
            );
        }
    }
}
