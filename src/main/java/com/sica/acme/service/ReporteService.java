package com.sica.acme.service;

import com.sica.acme.model.Incidente;
import com.sica.acme.model.Persona;
import com.sica.acme.model.Usuario;
import com.sica.acme.model.Visita;
import com.sica.acme.repository.PersonaRepositoryInterface;
import com.sica.acme.repository.VisitaRepositoryInterface;
import com.sica.acme.repository.IncidenteRepositoryInterface;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class ReporteService {
    private final PersonaRepositoryInterface personaRepository;
    private final VisitaRepositoryInterface visitaRepository;
    private final IncidenteRepositoryInterface incidenteRepository;
    private final PermisoService permisoService;
    public ReporteService(
            PersonaRepositoryInterface personaRepository,
            VisitaRepositoryInterface visitaRepository,
            IncidenteRepositoryInterface incidenteRepository,
            PermisoService permisoService) {
        this.personaRepository = Objects.requireNonNull(personaRepository);
        this.visitaRepository = Objects.requireNonNull(visitaRepository);
        this.incidenteRepository = Objects.requireNonNull(incidenteRepository);
        this.permisoService = Objects.requireNonNull(permisoService);
    }
    public Resumen obtenerResumen(Usuario usuario) throws SQLException {

        if (usuario == null || !usuario.isEstaActivo()) {
            throw new SecurityException(
                    "El usuario no está activo o no ha iniciado sesión."
            );
        }
        if (!permisoService.tienePermiso(usuario, "consultar_reportes")) {
            throw new SecurityException(
                    "No tienes permiso para consultar reportes."
            );
        }
        List<Persona> personas = personaRepository.listarTodos();
        List<Visita> visitas = visitaRepository.listarTodos();
        List<Incidente> incidentes = incidenteRepository.listarTodos();
        long trabajadores = personas.stream()
                .filter(p -> "Trabajador".equalsIgnoreCase(p.getTipoPersona()))
                .count();
        long invitados = personas.stream()
                .filter(p -> "Invitado".equalsIgnoreCase(p.getTipoPersona()))
                .count();
        Map<String, Long> visitasPorEstado = new LinkedHashMap<>();

        visitasPorEstado.put("Dentro", 0L);
        visitasPorEstado.put("Fuera", 0L);
        visitasPorEstado.put("Pendiente de Aprobación", 0L);
        visitasPorEstado.put("Aprobado", 0L);
        visitasPorEstado.put("Rechazado", 0L);
        visitasPorEstado.put("Expirado", 0L);
        visitasPorEstado.put("Cerrada por Sistema (Salida Olvidada)", 0L);
        visitasPorEstado.put(
                "Pendiente de Aprobación por Olvido de Identificación", 0L
        );
        for (Visita visita : visitas) {
            String estado = obtenerNombreEstado(visita.getEstadoVisitaId());
            if (estado != null) {
                visitasPorEstado.merge(estado, 1L, Long::sum);
            }
        }
        return new Resumen(
                personas.size(),
                trabajadores,
                invitados,
                visitas.size(),
                incidentes.size(),
                visitasPorEstado
        );
    }
    private String obtenerNombreEstado(int estadoId) {
        return switch (estadoId) {
            case 1 -> "Dentro";
            case 2 -> "Fuera";
            case 3 -> "Pendiente de Aprobación";
            case 4 -> "Aprobado";
            case 5 -> "Rechazado";
            case 6 -> "Expirado";
            case 7 -> "Cerrada por Sistema (Salida Olvidada)";
            case 8 -> "Pendiente de Aprobación por Olvido de Identificación";
            default -> null;
        };
    }
    public static class Resumen {
        private final long totalPersonas;
        private final long totalTrabajadores;
        private final long totalInvitados;
        private final long totalVisitas;
        private final long totalIncidentes;
        private final Map<String, Long> visitasPorEstado;
        public Resumen(
                long totalPersonas,
                long totalTrabajadores,
                long totalInvitados,
                long totalVisitas,
                long totalIncidentes,
                Map<String, Long> visitasPorEstado) {
            this.totalPersonas = totalPersonas;
            this.totalTrabajadores = totalTrabajadores;
            this.totalInvitados = totalInvitados;
            this.totalVisitas = totalVisitas;
            this.totalIncidentes = totalIncidentes;
            this.visitasPorEstado = visitasPorEstado;
        }
        public long getTotalPersonas() {
            return totalPersonas;
        }
        public long getTotalTrabajadores() {
            return totalTrabajadores;
        }
        public long getTotalInvitados() {
            return totalInvitados;
        }
        public long getTotalVisitas() {
            return totalVisitas;
        }
        public long getTotalIncidentes() {
            return totalIncidentes;
        }
        public Map<String, Long> getVisitasPorEstado() {
            return visitasPorEstado;
        }
    }
}