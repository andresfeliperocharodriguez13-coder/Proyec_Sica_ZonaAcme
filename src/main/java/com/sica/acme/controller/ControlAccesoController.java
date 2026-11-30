package com.sica.acme.controller;

import com.sica.acme.model.Persona;
import com.sica.acme.model.RegistroAcceso;
import com.sica.acme.model.ResultadoAccesoQR;
import com.sica.acme.model.Usuario;
import com.sica.acme.repository.AuditoriaRepository;
import com.sica.acme.repository.CredencialPersonaRepository;
import com.sica.acme.repository.PermisoRepository;
import com.sica.acme.repository.PersonaRepository;
import com.sica.acme.repository.RegistroAccesoRepository;
import com.sica.acme.repository.VisitaRepository;
import com.sica.acme.service.AuditoriaService;
import com.sica.acme.service.ControlAccesoService;
import com.sica.acme.service.CredencialPersonaService;
import com.sica.acme.service.LectorQRService;
import com.sica.acme.service.PermisoService;
import com.sica.acme.service.ReconocimientoFacialService;
import com.sica.acme.service.VisitaService;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import java.io.File;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ControlAccesoController {
    @FXML
    private Label lblNombrePersona;

    @FXML
    private Label lblDocumento;

    @FXML
    private Label lblTipoPersona;

    @FXML
    private Label lblEmpresa;

    @FXML
    private Label lblEstadoAcceso;

    @FXML
    private Label lblResultado;

    @FXML
    private Label lblInstruccion;

    @FXML
    private Button btnRegistrarMovimiento;

    @FXML
    private Button btnReconocerRostro;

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

    private final CredencialPersonaService credencialService =
            new CredencialPersonaService(
                    new CredencialPersonaRepository(),
                    new VisitaRepository(),
                    new PersonaRepository()
            );

    private final LectorQRService lectorQRService =
            new LectorQRService();

    private final ReconocimientoFacialService reconocimientoFacialService =
            new ReconocimientoFacialService();

    private final ControlAccesoService controlAccesoService =
            new ControlAccesoService(
                    new RegistroAccesoRepository(),
                    permisoService,
                    visitaService,
                    auditoriaService
            );

    private Usuario usuario;

    private ResultadoAccesoQR resultadoPendiente;

    @FXML
    private void initialize() {

        colPersona.setCellValueFactory(
                celda -> new javafx.beans.property.SimpleIntegerProperty(
                        celda.getValue().getPersonaId()
                ).asObject()
        );

        colMovimiento.setCellValueFactory(
                celda -> new ReadOnlyStringWrapper(
                        celda.getValue().getTipoMovimiento()
                )
        );

        colFecha.setCellValueFactory(celda -> {

            if (celda.getValue().getFechaHora() == null) {
                return new ReadOnlyStringWrapper("-");
            }

            return new ReadOnlyStringWrapper(
                    celda.getValue().getFechaHora().format(
                            DateTimeFormatter.ofPattern(
                                    "dd/MM/yyyy HH:mm:ss"
                            )
                    )
            );
        });

        btnRegistrarMovimiento.setDisable(true);

        limpiarIdentificacion();
    }

    @FXML
    private TableView<RegistroAcceso> tablaMovimientos;

    @FXML
    private TableColumn<RegistroAcceso, Integer> colPersona;

    @FXML
    private TableColumn<RegistroAcceso, String> colMovimiento;

    @FXML
    private TableColumn<RegistroAcceso, String> colFecha;

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
        cargarMovimientos();
    }

    // IDENTIFICACIÓN MEDIANTE CÓDIGO QR.

    @FXML
    private void handleSeleccionarQR() {

        if (usuario == null) {
            mostrarAlerta(
                    Alert.AlertType.WARNING,
                    "Sesión requerida",
                    "No se encontró el usuario conectado."
            );
            return;
        }

        FileChooser selector = new FileChooser();
        selector.setTitle("Seleccionar código QR");

        selector.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter(
                        "Imágenes",
                        "*.png",
                        "*.jpg",
                        "*.jpeg"
                )
        );

        File archivo = selector.showOpenDialog(
                lblResultado.getScene().getWindow()
        );

        if (archivo == null) {
            return;
        }

        try {

            String contenidoQR =
                    lectorQRService.leerCodigoQR(archivo);

            resultadoPendiente =
                    credencialService.validarAcceso(contenidoQR);

            mostrarPersonaIdentificada(
                    resultadoPendiente.getPersona()
            );

        } catch (SecurityException e) {

            rechazarIdentificacion(
                    "ACCESO DENEGADO",
                    e.getMessage()
            );

        } catch (Exception e) {

            rechazarIdentificacion(
                    "NO SE PUDO IDENTIFICAR",
                    e.getMessage() == null
                            ? "El código QR no es válido o no se pudo leer."
                            : e.getMessage()
            );

            e.printStackTrace();
        }
    }

    // IDENTIFICACIÓN MEDIANTE RECONOCIMIENTO FACIAL.

    @FXML
    private void handleReconocerRostro() {

        if (usuario == null) {
            mostrarAlerta(
                    Alert.AlertType.WARNING,
                    "Sesión requerida",
                    "No se encontró el usuario conectado."
            );
            return;
        }

        if (btnReconocerRostro == null) {
            return;
        }

        resultadoPendiente = null;
        btnRegistrarMovimiento.setDisable(true);
        btnReconocerRostro.setDisable(true);

        mostrarResultado(
                "INICIANDO CÁMARA",
                "Mira hacia la cámara para identificar a la persona.",
                true
        );

        Task<Integer> tarea = new Task<>() {

            @Override
            protected Integer call() throws Exception {
                return reconocimientoFacialService.reconocerRostro();
            }
        };

        tarea.setOnSucceeded(event -> {

            btnReconocerRostro.setDisable(false);

            Integer personaId = tarea.getValue();

            if (personaId == null || personaId <= 0) {

                rechazarIdentificacion(
                        "IDENTIFICACIÓN CANCELADA",
                        "No se reconoció ningún rostro. Puedes intentarlo nuevamente."
                );

                return;
            }

            procesarPersonaReconocida(personaId);
        });

        tarea.setOnFailed(event -> {

            btnReconocerRostro.setDisable(false);

            Throwable error = tarea.getException();

            rechazarIdentificacion(
                    "ERROR DE RECONOCIMIENTO",
                    error == null || error.getMessage() == null
                            ? "No fue posible utilizar la cámara."
                            : error.getMessage()
            );

            if (error != null) {
                error.printStackTrace();
            }
        });

        Thread hilo = new Thread(
                tarea,
                "reconocimiento-facial"
        );

        hilo.setDaemon(true);
        hilo.start();
    }

    // VALIDAR LA PERSONA IDENTIFICADA POR SU ROSTRO.

    private void procesarPersonaReconocida(int personaId) {

        try {

            resultadoPendiente =
                    credencialService.validarAccesoPorPersonaId(personaId);

            mostrarPersonaIdentificada(
                    resultadoPendiente.getPersona()
            );

        } catch (SecurityException e) {

            rechazarIdentificacion(
                    "ACCESO DENEGADO",
                    e.getMessage()
            );

        } catch (Exception e) {

            rechazarIdentificacion(
                    "ERROR DE VALIDACIÓN",
                    e.getMessage() == null
                            ? "No fue posible validar a la persona."
                            : e.getMessage()
            );

            e.printStackTrace();
        }
    }

    // MOSTRAR LOS DATOS DE LA PERSONA IDENTIFICADA.

    private void mostrarPersonaIdentificada(Persona persona) {

        lblNombrePersona.setText(persona.getNombre());

        lblDocumento.setText(
                persona.getDocumentoIdentidad()
        );

        lblTipoPersona.setText(
                persona.getTipoPersona()
        );

        lblEmpresa.setText(
                persona.getEmpresaId() == null
                        ? "Sin empresa registrada"
                        : "Empresa ID: " + persona.getEmpresaId()
        );

        lblEstadoAcceso.setText("Activo");

        String movimiento;

        if (resultadoPendiente.esTrabajador()) {

            movimiento =
                    "El sistema verificará si corresponde registrar entrada o salida.";

        } else {

            movimiento = resultadoPendiente.getVisita() != null
                    && resultadoPendiente.getVisita().getEstadoVisitaId() == 1
                    ? "Visita activa: corresponde registrar la salida."
                    : "Visita aprobada: corresponde registrar la entrada.";
        }

        mostrarResultado(
                "PERSONA IDENTIFICADA",
                movimiento,
                true
        );

        btnRegistrarMovimiento.setDisable(false);
    }

    // REGISTRAR ENTRADA O SALIDA.

    @FXML
    private void handleRegistrarMovimiento() {

        if (resultadoPendiente == null || usuario == null) {

            mostrarAlerta(
                    Alert.AlertType.WARNING,
                    "Identificación requerida",
                    "Primero debes identificar a una persona mediante QR o reconocimiento facial."
            );

            return;
        }

        try {

            String mensaje =
                    controlAccesoService.registrarMovimiento(
                            resultadoPendiente,
                            usuario
                    );

            mostrarResultado(
                    "ACCESO REGISTRADO",
                    mensaje,
                    true
            );

            resultadoPendiente = null;

            btnRegistrarMovimiento.setDisable(true);

            cargarMovimientos();

        } catch (SecurityException | IllegalStateException e) {

            rechazarIdentificacion(
                    "ACCESO DENEGADO",
                    e.getMessage()
            );

        } catch (IllegalArgumentException e) {

            rechazarIdentificacion(
                    "OPERACIÓN NO VÁLIDA",
                    e.getMessage()
            );

        } catch (SQLException e) {

            mostrarResultado(
                    "ERROR DE BASE DE DATOS",
                    "No fue posible guardar el movimiento.",
                    false
            );

            e.printStackTrace();

        } catch (Exception e) {

            mostrarResultado(
                    "ERROR",
                    e.getMessage() == null
                            ? "No fue posible registrar el movimiento."
                            : e.getMessage(),
                    false
            );

            e.printStackTrace();
        }
    }

    // LIMPIAR IDENTIFICACIÓN.

    @FXML
    private void handleLimpiar() {

        resultadoPendiente = null;

        limpiarIdentificacion();
    }

    private void limpiarIdentificacion() {

        lblNombrePersona.setText("Esperando identificación");
        lblDocumento.setText("-");
        lblTipoPersona.setText("-");
        lblEmpresa.setText("-");
        lblEstadoAcceso.setText("-");

        lblResultado.setText("SIN IDENTIFICAR");

        lblInstruccion.setText(
                "Selecciona una imagen QR o utiliza la cámara."
        );

        lblResultado.setStyle(
                "-fx-text-fill: #64748b;"
        );

        btnRegistrarMovimiento.setDisable(true);
    }

    // MOSTRAR ERRORES DE IDENTIFICACIÓN.

    private void rechazarIdentificacion(
            String titulo,
            String mensaje) {

        resultadoPendiente = null;

        btnRegistrarMovimiento.setDisable(true);

        mostrarResultado(
                titulo,
                mensaje == null
                        ? "No fue posible completar la identificación."
                        : mensaje,
                false
        );
    }

    private void mostrarResultado(
            String titulo,
            String mensaje,
            boolean autorizado) {

        lblResultado.setText(titulo);

        lblInstruccion.setText(mensaje);

        lblResultado.setStyle(
                autorizado
                        ? "-fx-text-fill: #15803d;"
                        : "-fx-text-fill: #dc2626;"
        );
    }

    // CARGAR HISTORIAL DE MOVIMIENTOS.

    private void cargarMovimientos() {

        if (usuario == null) {
            return;
        }

        try {

            List<RegistroAcceso> movimientos =
                    new RegistroAccesoRepository()
                            .listarRecientes(15);

            tablaMovimientos.setItems(
                    FXCollections.observableArrayList(movimientos)
            );

        } catch (SQLException e) {

            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error al cargar movimientos",
                    "No fue posible consultar el historial de accesos."
            );

            e.printStackTrace();
        }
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
