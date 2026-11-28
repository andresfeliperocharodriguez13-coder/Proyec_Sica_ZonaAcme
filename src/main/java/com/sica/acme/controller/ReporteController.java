package com.sica.acme.controller;

import com.sica.acme.model.Usuario;
import com.sica.acme.repository.IncidenteRepository;
import com.sica.acme.repository.PersonaRepository;
import com.sica.acme.repository.PermisoRepository;
import com.sica.acme.repository.VisitaRepository;
import com.sica.acme.service.PermisoService;
import com.sica.acme.service.ReporteService;
import com.sica.acme.service.ReporteService.Resumen;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.Map;

public class ReporteController {
    @FXML private Label lblTotalPersonas;
    @FXML private Label lblTrabajadores;
    @FXML private Label lblInvitados;
    @FXML private Label lblTotalVisitas;
    @FXML private Label lblTotalIncidentes;
    @FXML private VBox contenedorEstados;
    private Usuario usuario;
    private final PermisoService permisoService =
            new PermisoService(new PermisoRepository());
    private final ReporteService reporteService =
            new ReporteService(
                    new PersonaRepository(),
                    new VisitaRepository(),
                    new IncidenteRepository(),
                    permisoService
            );
    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
        cargarReportes();
    }
    @FXML
    private void handleActualizar() {
        cargarReportes();
    }
    private void cargarReportes() {
        try {
            Resumen resumen = reporteService.obtenerResumen(usuario);
            lblTotalPersonas.setText(
                    String.valueOf(resumen.getTotalPersonas())
            );
            lblTrabajadores.setText(
                    String.valueOf(resumen.getTotalTrabajadores())
            );
            lblInvitados.setText(
                    String.valueOf(resumen.getTotalInvitados())
            );
            lblTotalVisitas.setText(
                    String.valueOf(resumen.getTotalVisitas())
            );
            lblTotalIncidentes.setText(
                    String.valueOf(resumen.getTotalIncidentes())
            );
            mostrarVisitasPorEstado(resumen.getVisitasPorEstado());
        } catch (SQLException | SecurityException e) {
            mostrarAlerta("Error al cargar reportes", e.getMessage());
        }
    }
    private void mostrarVisitasPorEstado(Map<String, Long> visitasPorEstado) {
        contenedorEstados.getChildren().clear();
        visitasPorEstado.forEach((estado, cantidad) -> {
            Label etiqueta = new Label(
                    estado + ": " + cantidad
            );
            etiqueta.getStyleClass().add("descripcion-seccion");
            etiqueta.setWrapText(true);
            contenedorEstados.getChildren().add(etiqueta);
        });
    }
    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}