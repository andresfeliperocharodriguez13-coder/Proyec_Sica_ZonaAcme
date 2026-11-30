package com.sica.acme.controller;

import com.sica.acme.model.Usuario;
import javafx.scene.Parent;
import java.io.IOException;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
public class DashboardController {

    @FXML
    private Label lblNombre;

    @FXML
    private Label lblCorreo;

    @FXML
    private Label lblRol;

    @FXML
    private Label lblTituloContenido;

    @FXML
    private Label lblDescripcionContenido;

    @FXML
    private StackPane contenidoCentral;

    private Usuario usuario;
    private Node contenidoInicial;

    @FXML
    private void initialize() {
        if (!contenidoCentral.getChildren().isEmpty()) {
            contenidoInicial = contenidoCentral.getChildren().get(0);
        }
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;

        if (usuario != null) {
            lblNombre.setText(usuario.getNombre());
            lblCorreo.setText(usuario.getEmail());
            lblRol.setText(usuario.getRol().getNombreRol());
        }
    }

    @FXML
    private void handlePanelPrincipal() {
        if (contenidoInicial != null) {
            contenidoCentral.getChildren().setAll(contenidoInicial);
        }

        lblTituloContenido.setText("Bienvenido a SICA");
        lblDescripcionContenido.setText(
                "Sistema de control de acceso de Zona Acme."
        );
    }

    @FXML
    private void handleUsuarios() {
        cargarModulo(
                "/com/sica/acme/view/usuarios-view.fxml",
                UsuarioController.class,
                controller -> controller.setUsuario(usuario)
        );
    }

    @FXML
    private void handleEmpresas() {
        cargarModulo(
                "/com/sica/acme/view/empresas-view.fxml",
                EmpresaController.class,
                controller -> controller.setUsuario(usuario)
        );
    }

    @FXML
    private void handlePersonas() {
        cargarModulo(
                "/com/sica/acme/view/personas-view.fxml",
                PersonaController.class,
                controller -> controller.setUsuario(usuario)
        );
    }

    @FXML
    private void handleVisitas() {
        cargarModulo(
                "/com/sica/acme/view/visitas-view.fxml",
                VisitaController.class,
                controller -> controller.setUsuario(usuario)
        );
    }

    @FXML
    private void handleControlAcceso() {
        cargarModulo(
                "/com/sica/acme/view/control-acceso-view.fxml",
                ControlAccesoController.class,
                controller -> controller.setUsuario(usuario)
        );
    }

    @FXML
    private void handleAprobaciones() {
        cargarModulo(
                "/com/sica/acme/view/aprobaciones-view.fxml",
                AprobacionController.class,
                controller -> controller.setUsuario(usuario)
        );
    }

    @FXML
    private void handleIncidentes() {
        cargarModulo(
                "/com/sica/acme/view/incidentes-view.fxml",
                IncidenteController.class,
                controller -> controller.setUsuario(usuario)
        );
    }

    @FXML
    private void handleReportes() {
        cargarModulo(
                "/com/sica/acme/view/reportes-view.fxml",
                ReporteController.class,
                controller -> controller.setUsuario(usuario)
        );
    }

    private <T> void cargarModulo(
            String ruta,
            Class<T> tipoControlador,
            Consumer<T> configuracion) {

        if (usuario == null) {
            mostrarAlerta(
                    "Sesión no válida",
                    "No se encontró un usuario conectado."
            );
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(ruta)
            );

            Node vista = loader.load();

            T controlador = loader.getController();
            configuracion.accept(controlador);

            contenidoCentral.getChildren().setAll(vista);

        } catch (IOException | RuntimeException e) {
            mostrarAlerta(
                    "Error al abrir el módulo",
                    "No fue posible cargar la sección solicitada."
            );

            e.printStackTrace();
        }
    }

    @FXML
    private void handleCerrarSesion() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/sica/acme/view/login-view.fxml"
                    )
            );

            Parent vista = loader.load();

            Stage escenario = (Stage) lblNombre
                    .getScene()
                    .getWindow();

            escenario.setScene(new Scene(vista));
            escenario.setTitle("SICA - Inicio de sesión");
            escenario.centerOnScreen();

        } catch (IOException e) {
            mostrarAlerta(
                    "Error al cerrar sesión",
                    "No fue posible regresar al inicio de sesión."
            );

            e.printStackTrace();
        }
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
