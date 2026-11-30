package com.sica.acme.model;

public class ResultadoAccesoQR {

    private final Persona persona;
    private final Visita visita;

    public ResultadoAccesoQR(Persona persona, Visita visita) {
        this.persona = persona;
        this.visita = visita;
    }

    public Persona getPersona() {
        return persona;
    }

    public Visita getVisita() {
        return visita;
    }

    public boolean esTrabajador() {
        return "Trabajador".equalsIgnoreCase(
                persona.getTipoPersona()
        );
    }

    public boolean esInvitado() {
        return "Invitado".equalsIgnoreCase(
                persona.getTipoPersona()
        );
    }
}
