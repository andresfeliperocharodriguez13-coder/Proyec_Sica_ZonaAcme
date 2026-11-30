package com.sica.acme.model;

import java.time.LocalDateTime;
public class RegistroAcceso {
    private int id;
    private int personaId;
    private int usuarioGuardiaId;
    private Integer visitaId;
    private String tipoMovimiento;
    private LocalDateTime fechaHora;

    public RegistroAcceso() {
    }

    public RegistroAcceso(
            int id,
            int personaId,
            int usuarioGuardiaId,
            Integer visitaId,
            String tipoMovimiento,
            LocalDateTime fechaHora) {

        this.id = id;
        this.personaId = personaId;
        this.usuarioGuardiaId = usuarioGuardiaId;
        this.visitaId = visitaId;
        this.tipoMovimiento = tipoMovimiento;
        this.fechaHora = fechaHora;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getPersonaId() {
        return personaId;
    }

    public void setPersonaId(int personaId) {
        this.personaId = personaId;
    }

    public int getUsuarioGuardiaId() {
        return usuarioGuardiaId;
    }

    public void setUsuarioGuardiaId(int usuarioGuardiaId) {
        this.usuarioGuardiaId = usuarioGuardiaId;
    }

    public Integer getVisitaId() {
        return visitaId;
    }

    public void setVisitaId(Integer visitaId) {
        this.visitaId = visitaId;
    }

    public String getTipoMovimiento() {
        return tipoMovimiento;
    }

    public void setTipoMovimiento(String tipoMovimiento) {
        this.tipoMovimiento = tipoMovimiento;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }
}
