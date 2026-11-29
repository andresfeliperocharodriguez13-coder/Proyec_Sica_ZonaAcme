package com.sica.acme.controller;

import com.sica.acme.model.Usuario;
import com.sica.acme.model.Visita;
import com.sica.acme.repository.AuditoriaRepository;
import com.sica.acme.service.AuditoriaService;
import com.sica.acme.repository.PermisoRepository;
import com.sica.acme.repository.VisitaRepository;

import com.sica.acme.service.PermisoService;
import com.sica.acme.service.VisitaService;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.*;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class AprobacionController {

    @FXML private TableView<Visita> tablaAprobaciones;

    @FXML private TableColumn<Visita, String> colId;
    @FXML private TableColumn<Visita, String> colPersona;
    @FXML private TableColumn<Visita, String> colFecha;
    @FXML private TableColumn<Visita, String> colEstado;

    @FXML private Button btnAprobar;
    @FXML private Button btnRechazar;
    @FXML private Button btnActualizar;

    private Usuario usuario;

    private final PermisoService permisoService =
            new PermisoService(new PermisoRepository());

    private final AuditoriaService auditoriaService =
        new AuditoriaService(new AuditoriaRepository());

        private final VisitaService visitaService =
                new VisitaService(
                        new VisitaRepository(),
                        permisoService,
                        auditoriaService
                );

    @FXML
    private void initialize() {
        configurarTabla();
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
        actualizarPermisos();
        cargarAprobaciones();
    }

    private void configurarTabla() {

        colId.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        String.valueOf(data.getValue().getId())
                )
        );

        colPersona.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        "Persona ID: " + data.getValue().getPersonaId()
                )
        );

        colFecha.setCellValueFactory(data -> {
            LocalDateTime fecha =
                    data.getValue().getFechaProgramada();

            String resultado = fecha == null
                    ? ""
                    : fecha.format(
                            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                    );

            return new ReadOnlyStringWrapper(resultado);
        });

        colEstado.setCellValueFactory(data -> {
            int estado = data.getValue().getEstadoVisitaId();

            String nombre = estado == 3
                    ? "Pendiente de aprobación"
                    : "Pendiente por olvido";

            return new ReadOnlyStringWrapper(nombre);
        });
    }

    private void actualizarPermisos() {

        if (usuario == null) {
            return;
        }

        try {
            btnAprobar.setDisable(
                    !permisoService.tienePermiso(
                            usuario, "aprobar_visita"
                    )
            );

            btnRechazar.setDisable(
                    !permisoService.tienePermiso(
                            usuario, "rechazar_visita"
                    )
            );

            btnActualizar.setDisable(
                    !permisoService.tienePermiso(
                            usuario, "consultar_visitas"
                    )
            );

        } catch (SQLException e) {
            mostrarAlerta(
                    "Error de permisos",
                    "No fue posible consultar los permisos."
            );
        }
    }

    private void cargarAprobaciones() {

        if (usuario == null) {
            return;
        }

        try {
            List<Visita> visitas =
                    visitaService.listarVisitas(usuario);

            List<Visita> pendientes = visitas.stream()
                    .filter(visita ->
                            visita.getEstadoVisitaId() == 3
                            || visita.getEstadoVisitaId() == 8
                    )
                    .toList();

            tablaAprobaciones.setItems(
                    FXCollections.observableArrayList(pendientes)
            );

        } catch (Exception e) {
            mostrarAlerta(
                    "Error al cargar aprobaciones",
                    e.getMessage()
            );
        }
    }

    @FXML
    private void handleAprobar() {
        ejecutarAccion(true);
    }

    @FXML
    private void handleRechazar() {
        ejecutarAccion(false);
    }

    private void ejecutarAccion(boolean aprobar) {

        Visita seleccionada =
                tablaAprobaciones.getSelectionModel()
                        .getSelectedItem();

        if (seleccionada == null) {
            mostrarAlerta(
                    "Selecciona una visita",
                    "Debes seleccionar una solicitud de la tabla."
            );
            return;
        }

        try {
            if (aprobar) {
                visitaService.aprobarVisita(
                        seleccionada.getId(), usuario
                );

                mostrarMensaje(
                        "Visita aprobada",
                        "La solicitud fue aprobada correctamente."
                );

            } else {
                visitaService.rechazarVisita(
                        seleccionada.getId(), usuario
                );

                mostrarMensaje(
                        "Visita rechazada",
                        "La solicitud fue rechazada."
                );
            }

            cargarAprobaciones();

        } catch (Exception e) {
            mostrarAlerta(
                    "No se pudo realizar la operación",
                    e.getMessage()
            );
        }
    }

    @FXML
    private void handleActualizar() {
        cargarAprobaciones();
    }

    private void mostrarAlerta(String titulo, String mensaje) {

        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(
                mensaje == null ? "Ha ocurrido un error." : mensaje
        );
        alerta.showAndWait();
    }

    private void mostrarMensaje(String titulo, String mensaje) {

        Alert alerta = new Alert(Alert.AlertType.INFORMATION);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
