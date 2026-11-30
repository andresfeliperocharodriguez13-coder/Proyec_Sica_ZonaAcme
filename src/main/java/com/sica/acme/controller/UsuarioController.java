
package com.sica.acme.controller;

import com.sica.acme.model.Empresa;
import com.sica.acme.model.Rol;
import com.sica.acme.model.Usuario;
import com.sica.acme.repository.AuditoriaRepository;
import com.sica.acme.repository.EmpresaRepository;
import com.sica.acme.repository.PermisoRepository;
import com.sica.acme.repository.RolRepository;
import com.sica.acme.repository.UsuarioRepository;
import com.sica.acme.service.AuditoriaService;
import com.sica.acme.service.EmpresaService;
import com.sica.acme.service.PermisoService;
import com.sica.acme.service.UsuarioService;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.util.List;

public class UsuarioController {

    @FXML
    private TextField txtNombre;

    @FXML
    private TextField txtEmail;

    @FXML
    private PasswordField txtContrasena;

    @FXML
    private ComboBox<Rol> cbRol;

    @FXML
    private ComboBox<Empresa> cbEmpresa;

    @FXML
    private VBox contenedorEmpresa;

    @FXML
    private Button btnCrear;

    @FXML
    private Label lblEstado;

    private Usuario usuario;

    private final PermisoService permisoService =
            new PermisoService(new PermisoRepository());

    private final AuditoriaService auditoriaService =
            new AuditoriaService(new AuditoriaRepository());

    private final UsuarioService usuarioService =
            new UsuarioService(
                    new UsuarioRepository(),
                    new RolRepository(),
                    new EmpresaRepository(),
                    permisoService,
                    auditoriaService
            );

    private final EmpresaService empresaService =
            new EmpresaService(
                    new EmpresaRepository(),
                    permisoService,
                    auditoriaService
            );

    @FXML
    private void initialize() {
        configurarCombos();

        cbRol.valueProperty().addListener(
                (observable, anterior, seleccionado) ->
                        actualizarCampoEmpresa(seleccionado)
        );

        contenedorEmpresa.setVisible(false);
        contenedorEmpresa.setManaged(false);
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
        cargarDatosIniciales();
    }

    private void configurarCombos() {
        cbRol.setConverter(new StringConverter<>() {

            @Override
            public String toString(Rol rol) {
                return rol == null ? "" : rol.getNombreRol();
            }

            @Override
            public Rol fromString(String texto) {
                return null;
            }
        });

        cbEmpresa.setConverter(new StringConverter<>() {

            @Override
            public String toString(Empresa empresa) {
                return empresa == null ? "" : empresa.getNombre();
            }

            @Override
            public Empresa fromString(String texto) {
                return null;
            }
        });
    }

    private void cargarDatosIniciales() {
        try {
            boolean tienePermiso =
                    permisoService.tienePermiso(
                            usuario,
                            "crear_usuario"
                    );

            btnCrear.setDisable(!tienePermiso);

            if (!tienePermiso) {
                lblEstado.setText(
                        "No tienes permiso para registrar usuarios."
                );
                return;
            }

            List<Rol> roles = new RolRepository().listarTodos();

            cbRol.setItems(
                    FXCollections.observableArrayList(roles)
            );

            List<Empresa> empresas =
                    empresaService.listarEmpresas(usuario);

            cbEmpresa.setItems(
                    FXCollections.observableArrayList(empresas)
            );

            lblEstado.setText(
                    "Completa los datos para registrar un nuevo usuario."
            );

        } catch (SQLException | SecurityException e) {
            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error",
                    "No fue posible cargar los datos: " + e.getMessage()
            );
        }
    }

    private void actualizarCampoEmpresa(Rol rol) {

        boolean necesitaEmpresa =
                rol != null
                && "Funcionario de Empresa".equalsIgnoreCase(
                        rol.getNombreRol()
                );

        contenedorEmpresa.setVisible(necesitaEmpresa);
        contenedorEmpresa.setManaged(necesitaEmpresa);

        if (!necesitaEmpresa) {
            cbEmpresa.getSelectionModel().clearSelection();
        }
    }

    @FXML
    private void handleCrearUsuario() {
        try {
            Rol rolSeleccionado = cbRol.getValue();
            Empresa empresaSeleccionada = cbEmpresa.getValue();

            Integer empresaId = null;

            if (rolSeleccionado != null
                    && "Funcionario de Empresa".equalsIgnoreCase(
                            rolSeleccionado.getNombreRol())) {

                if (empresaSeleccionada == null) {
                    mostrarAlerta(
                            Alert.AlertType.WARNING,
                            "Empresa requerida",
                            "Debes seleccionar una empresa para este usuario."
                    );
                    return;
                }

                empresaId = empresaSeleccionada.getId();
            }

            Usuario nuevoUsuario = new Usuario(
                    0,
                    txtNombre.getText(),
                    txtEmail.getText(),
                    null,
                    rolSeleccionado,
                    true,
                    empresaId
            );

            usuarioService.crearUsuario(
                    nuevoUsuario,
                    txtContrasena.getText(),
                    usuario
            );

            mostrarAlerta(
                    Alert.AlertType.INFORMATION,
                    "Usuario registrado",
                    "El usuario se creó correctamente."
            );

            limpiarFormulario();

            lblEstado.setText(
                    "Usuario registrado correctamente."
            );

        } catch (SQLException | IllegalArgumentException
                 | SecurityException e) {

            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "No se pudo registrar",
                    e.getMessage()
            );
        }
    }

    @FXML
    private void handleLimpiar() {
        limpiarFormulario();
    }

    private void limpiarFormulario() {
        txtNombre.clear();
        txtEmail.clear();
        txtContrasena.clear();

        cbRol.getSelectionModel().clearSelection();
        cbEmpresa.getSelectionModel().clearSelection();

        contenedorEmpresa.setVisible(false);
        contenedorEmpresa.setManaged(false);
    }

    private void mostrarAlerta(
            Alert.AlertType tipo,
            String titulo,
            String mensaje) {

        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}