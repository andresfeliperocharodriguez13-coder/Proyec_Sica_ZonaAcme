
package com.sica.acme.controller;

import com.sica.acme.model.Empresa;
import com.sica.acme.model.Persona;
import com.sica.acme.model.Usuario;
import com.sica.acme.repository.AuditoriaRepository;
import com.sica.acme.repository.CredencialPersonaRepository;
import com.sica.acme.repository.EmpresaRepository;
import com.sica.acme.repository.PermisoRepository;
import com.sica.acme.repository.PersonaRepository;
import com.sica.acme.service.AuditoriaService;
import com.sica.acme.service.CredencialPersonaService;
import com.sica.acme.service.EmpresaService;
import com.sica.acme.service.PermisoService;
import com.sica.acme.service.PersonaService;
import com.sica.acme.service.ReconocimientoFacialService;

import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.imageio.ImageIO;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

public class PersonaController {

    // =========================================
    // TABLA Y COLUMNAS
    // =========================================

    @FXML
    private TableView<Persona> tablaPersonas;

    @FXML
    private TableColumn<Persona, Integer> colId;

    @FXML
    private TableColumn<Persona, String> colNombre;

    @FXML
    private TableColumn<Persona, String> colDocumento;

    @FXML
    private TableColumn<Persona, String> colTipo;

    @FXML
    private TableColumn<Persona, String> colEmpresa;

    @FXML
    private TableColumn<Persona, String> colEstado;


    // =========================================
    // SERVICIOS
    // =========================================

    private final PersonaService personaService =
            new PersonaService(
                    new PersonaRepository(),
                    new PermisoService(new PermisoRepository()),
                    new AuditoriaService(new AuditoriaRepository())
            );

    private final EmpresaService empresaService =
            new EmpresaService(
                    new EmpresaRepository(),
                    new PermisoService(new PermisoRepository()),
                    new AuditoriaService(new AuditoriaRepository())
            );

    private final ReconocimientoFacialService reconocimientoFacialService =
            new ReconocimientoFacialService();

    private final CredencialPersonaService credencialPersonaService =
            new CredencialPersonaService(
                    new CredencialPersonaRepository()
            );


    // =========================================
    // DATOS DEL CONTROLADOR
    // =========================================

    private Usuario usuario;

    private List<Empresa> empresasDisponibles = List.of();

    private final Map<Integer, String> nombresEmpresas =
            new HashMap<>();


    // =========================================
    // INICIALIZACIÓN
    // =========================================

    @FXML
    private void initialize() {

        colId.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>("id")
        );

        colNombre.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>("nombre")
        );

        colDocumento.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>(
                        "documentoIdentidad"
                )
        );

        colTipo.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>(
                        "tipoPersona"
                )
        );

        colEmpresa.setCellValueFactory(
                celda -> new ReadOnlyStringWrapper(
                        obtenerNombreEmpresa(
                                celda.getValue().getEmpresaId()
                        )
                )
        );

        colEstado.setCellValueFactory(
                celda -> new ReadOnlyStringWrapper(
                        obtenerNombreEstado(
                                celda.getValue().getEstadoAccesoId()
                        )
                )
        );

        configurarColumnaNombre();
        configurarColumnaTipo();
        configurarColumnaEstado();
    }


    // =========================================
    // AVATARES Y NOMBRES
    // =========================================

    private void configurarColumnaNombre() {

        colNombre.setCellFactory(columna -> new TableCell<>() {

            private final Circle circulo = new Circle(17);

            private final Label iniciales = new Label();

            private final Label nombre = new Label();

            private final StackPane avatar =
                    new StackPane(circulo, iniciales);

            private final HBox contenido =
                    new HBox(10, avatar, nombre);

            {
                contenido.setAlignment(Pos.CENTER_LEFT);

                circulo.getStyleClass().add("avatar-circle");
                iniciales.getStyleClass().add("avatar-initials");
                nombre.getStyleClass().add("avatar-name");
            }

            @Override
            protected void updateItem(String valor, boolean vacio) {

                super.updateItem(valor, vacio);

                if (vacio || valor == null || valor.isBlank()) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                nombre.setText(valor);
                iniciales.setText(obtenerIniciales(valor));

                setGraphic(contenido);
                setText(null);
            }
        });
    }


    // =========================================
    // TIPO DE PERSONA VISUAL
    // =========================================

    private void configurarColumnaTipo() {

        colTipo.setCellFactory(columna -> new TableCell<>() {

            private final Label etiqueta = new Label();

            @Override
            protected void updateItem(String tipo, boolean vacio) {

                super.updateItem(tipo, vacio);

                if (vacio || tipo == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                etiqueta.getStyleClass().setAll("tipo-badge");

                if ("Trabajador".equalsIgnoreCase(tipo)) {
                    etiqueta.getStyleClass().add("tipo-trabajador");
                } else {
                    etiqueta.getStyleClass().add("tipo-invitado");
                }

                etiqueta.setText(tipo);

                setGraphic(etiqueta);
                setText(null);
            }
        });
    }


    // =========================================
    // ESTADO DE ACCESO VISUAL
    // =========================================

    private void configurarColumnaEstado() {

        colEstado.setCellFactory(columna -> new TableCell<>() {

            private final Label etiqueta = new Label();

            @Override
            protected void updateItem(String estado, boolean vacio) {

                super.updateItem(estado, vacio);

                if (vacio || estado == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                etiqueta.getStyleClass().setAll("estado-badge");

                if ("Activo".equalsIgnoreCase(estado)) {
                    etiqueta.getStyleClass().add("estado-activo");
                } else {
                    etiqueta.getStyleClass().add("estado-restringido");
                }

                etiqueta.setText(estado);

                setGraphic(etiqueta);
                setText(null);
            }
        });
    }


    // =========================================
    // OBTENER INICIALES
    // =========================================

    private String obtenerIniciales(String nombreCompleto) {

        if (nombreCompleto == null || nombreCompleto.isBlank()) {
            return "?";
        }

        String[] partes = nombreCompleto.trim().split("\\s+");

        if (partes.length == 1) {
            return partes[0]
                    .substring(0, 1)
                    .toUpperCase();
        }

        return (
                partes[0].substring(0, 1)
                        + partes[partes.length - 1].substring(0, 1)
        ).toUpperCase();
    }


    // =========================================
    // RECIBIR USUARIO
    // =========================================

    public void setUsuario(Usuario usuario) {

        this.usuario = usuario;

        cargarEmpresasDisponibles();
        cargarPersonas();
    }


    // =========================================
    // CARGAR EMPRESAS
    // =========================================

    private void cargarEmpresasDisponibles() {

        if (usuario == null) {
            return;
        }

        try {

            empresasDisponibles =
                    empresaService.listarEmpresas(usuario);

            nombresEmpresas.clear();

            for (Empresa empresa : empresasDisponibles) {

                nombresEmpresas.put(
                        empresa.getId(),
                        empresa.getNombre()
                );
            }

        } catch (SecurityException e) {

            mostrarAlerta(
                    Alert.AlertType.WARNING,
                    "Acceso denegado",
                    e.getMessage()
            );

        } catch (SQLException e) {

            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error de conexión",
                    "No fue posible cargar las empresas."
            );

            e.printStackTrace();
        }
    }


    // =========================================
    // CARGAR PERSONAS
    // =========================================

    private void cargarPersonas() {

        if (usuario == null) {
            return;
        }

        try {

            List<Persona> personas =
                    personaService.listarPersonas(usuario);

            tablaPersonas.setItems(
                    FXCollections.observableArrayList(personas)
            );

        } catch (SecurityException e) {

            mostrarAlerta(
                    Alert.AlertType.WARNING,
                    "Acceso denegado",
                    e.getMessage()
            );

        } catch (SQLException e) {

            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error de conexión",
                    "No fue posible cargar las personas."
            );

            e.printStackTrace();
        }
    }


    // =========================================
    // ACTUALIZAR
    // =========================================

    @FXML
    private void handleActualizar() {

        cargarEmpresasDisponibles();
        cargarPersonas();
    }


    // =========================================
    // REGISTRAR PERSONA
    // =========================================

    @FXML
    private void handleNuevaPersona() {

        Dialog<Persona> dialog = new Dialog<>();

        dialog.setTitle("Nueva persona");
        dialog.setHeaderText("Registrar una nueva persona");

        ButtonType guardar = new ButtonType(
                "Guardar",
                ButtonBar.ButtonData.OK_DONE
        );

        ButtonType cancelar = new ButtonType(
                "Cancelar",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                guardar,
                cancelar
        );

        TextField txtNombre = new TextField();
        txtNombre.setPromptText("Nombre completo");

        TextField txtDocumento = new TextField();
        txtDocumento.setPromptText("Documento de identidad");

        ComboBox<String> cbTipo = new ComboBox<>(
                FXCollections.observableArrayList(
                        "Trabajador",
                        "Invitado"
                )
        );

        cbTipo.setPromptText("Selecciona el tipo");
        cbTipo.setValue("Trabajador");

        ComboBox<Empresa> cbEmpresa = crearComboEmpresas();

        Button btnOtraEmpresa = new Button("Otra empresa...");

        btnOtraEmpresa.setOnAction(
                evento -> handleOtraEmpresa(cbEmpresa)
        );

        HBox contenedorEmpresa = new HBox(
                10,
                cbEmpresa,
                btnOtraEmpresa
        );

        cbEmpresa.setPrefWidth(220);

        ComboBox<String> cbEstado = crearComboEstados();

        GridPane formulario = new GridPane();

        formulario.setHgap(10);
        formulario.setVgap(12);
        formulario.setPadding(new Insets(20));

        formulario.add(new Label("Nombre:"), 0, 0);
        formulario.add(txtNombre, 1, 0);

        formulario.add(new Label("Documento:"), 0, 1);
        formulario.add(txtDocumento, 1, 1);

        formulario.add(new Label("Tipo:"), 0, 2);
        formulario.add(cbTipo, 1, 2);

        formulario.add(new Label("Empresa:"), 0, 3);
        formulario.add(contenedorEmpresa, 1, 3);

        formulario.add(new Label("Estado:"), 0, 4);
        formulario.add(cbEstado, 1, 4);

        dialog.getDialogPane().setContent(formulario);

        Button botonGuardar = (Button)
                dialog.getDialogPane().lookupButton(guardar);

        botonGuardar.addEventFilter(
                ActionEvent.ACTION,
                evento -> {

                    if (txtNombre.getText() == null
                            || txtNombre.getText().isBlank()
                            || txtDocumento.getText() == null
                            || txtDocumento.getText().isBlank()
                            || cbTipo.getValue() == null
                            || cbEstado.getValue() == null) {

                        mostrarAlerta(
                                Alert.AlertType.WARNING,
                                "Datos incompletos",
                                "Completa el nombre, documento, tipo y estado."
                        );

                        evento.consume();
                    }
                }
        );

        dialog.setResultConverter(boton -> {

            if (boton == guardar) {

                Empresa empresaSeleccionada =
                        cbEmpresa.getValue();

                Integer empresaId =
                        empresaSeleccionada == null
                                ? null
                                : empresaSeleccionada.getId();

                return new Persona(
                        0,
                        txtNombre.getText().trim(),
                        txtDocumento.getText().trim(),
                        empresaId,
                        cbTipo.getValue(),
                        obtenerIdEstado(cbEstado.getValue()),
                        null
                );
            }

            return null;
        });

        Optional<Persona> resultado = dialog.showAndWait();

        resultado.ifPresent(persona -> {

            try {

                personaService.crearPersona(persona, usuario);

                cargarPersonas();

                mostrarAlerta(
                        Alert.AlertType.INFORMATION,
                        "Registro exitoso",
                        "La persona se registró correctamente."
                );

                mostrarOpcionesIdentificacion(persona);

            } catch (SecurityException e) {

                mostrarAlerta(
                        Alert.AlertType.WARNING,
                        "Acceso denegado",
                        e.getMessage()
                );

            } catch (IllegalArgumentException e) {

                mostrarAlerta(
                        Alert.AlertType.WARNING,
                        "Datos inválidos",
                        e.getMessage()
                );

            } catch (SQLException e) {

                mostrarAlerta(
                        Alert.AlertType.ERROR,
                        "Error de base de datos",
                        "No fue posible registrar la persona."
                );

                e.printStackTrace();
            }
        });
    }


    // =========================================
    // OPCIONES DE IDENTIFICACIÓN
    // =========================================

    private void mostrarOpcionesIdentificacion(Persona persona) {

        ButtonType generarQR = new ButtonType(
                "Generar código QR",
                ButtonBar.ButtonData.YES
        );

        ButtonType registrarRostro = new ButtonType(
                "Registrar rostro",
                ButtonBar.ButtonData.NO
        );

        ButtonType ambas = new ButtonType(
                "Realizar ambas",
                ButtonBar.ButtonData.OTHER
        );

        ButtonType ahoraNo = new ButtonType(
                "Ahora no",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        Alert opciones = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        opciones.setTitle("Identificación de persona");

        opciones.setHeaderText(
                "¿Cómo deseas identificar a " + persona.getNombre() + "?"
        );

        opciones.setContentText(
                "Puedes generar su código QR, registrar su rostro "
                        + "o configurar ambos métodos."
        );

        opciones.getButtonTypes().setAll(
                generarQR,
                registrarRostro,
                ambas,
                ahoraNo
        );

        Optional<ButtonType> respuesta = opciones.showAndWait();

        if (respuesta.isEmpty()) {
            return;
        }

        if (respuesta.get() == generarQR) {

            mostrarCodigoQR(persona);

        } else if (respuesta.get() == registrarRostro) {

            registrarRostro(persona);

        } else if (respuesta.get() == ambas) {

            mostrarCodigoQR(persona);
            registrarRostro(persona);
        }
    }


    // =========================================
    // GENERAR Y MOSTRAR QR PERSONAL
    // =========================================

    private void mostrarCodigoQR(Persona persona) {

        try {

            Image imagenQR =
                    credencialPersonaService.generarCredencial(
                            persona.getId()
                    );

            ImageView vistaQR = new ImageView(imagenQR);

            vistaQR.setFitWidth(280);
            vistaQR.setFitHeight(280);
            vistaQR.setPreserveRatio(true);
            vistaQR.setSmooth(false);

            ButtonType descargarQR = new ButtonType(
                    "Descargar PNG",
                    ButtonBar.ButtonData.YES
            );

            ButtonType cerrar = new ButtonType(
                    "Cerrar",
                    ButtonBar.ButtonData.CANCEL_CLOSE
            );

            Alert alerta = new Alert(
                    Alert.AlertType.CONFIRMATION
            );

            alerta.setTitle("Código QR personal");

            alerta.setHeaderText(
                    "Credencial de " + persona.getNombre()
            );

            alerta.setContentText(
                    "Este código identifica a la persona en SICA. "
                            + "No autoriza automáticamente su ingreso.\n\n"
                            + "Puedes descargarlo para utilizarlo posteriormente "
                            + "en el módulo de control de acceso."
            );

            alerta.setGraphic(vistaQR);

            alerta.getDialogPane().setPrefWidth(450);

            alerta.getButtonTypes().setAll(
                    descargarQR,
                    cerrar
            );

            Optional<ButtonType> respuesta = alerta.showAndWait();

            if (respuesta.isPresent()
                    && respuesta.get() == descargarQR) {

                guardarCodigoQR(persona, imagenQR);
            }

        } catch (Exception e) {

            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error al generar el QR",
                    e.getMessage() == null
                            ? "No fue posible generar la credencial."
                            : e.getMessage()
            );

            e.printStackTrace();
        }
    }


    // =========================================
    // DESCARGAR QR COMO PNG
    // =========================================

    private void guardarCodigoQR(Persona persona, Image imagenQR) {

        try {

            FileChooser selector = new FileChooser();

            selector.setTitle("Guardar código QR");

            selector.setInitialFileName(
                    "QR_" + persona.getNombre()
                            .replaceAll("[\\\\/:*?\"<>|]", "_")
                            + "_" + persona.getId() + ".png"
            );

            selector.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter(
                            "Imagen PNG",
                            "*.png"
                    )
            );

            File archivo = selector.showSaveDialog(
                    tablaPersonas.getScene().getWindow()
            );

            if (archivo == null) {
                return;
            }

            if (!archivo.getName().toLowerCase().endsWith(".png")) {
                archivo = new File(
                        archivo.getAbsolutePath() + ".png"
                );
            }

            int ancho = (int) imagenQR.getWidth();
            int alto = (int) imagenQR.getHeight();

            BufferedImage imagen = new BufferedImage(
                    ancho,
                    alto,
                    BufferedImage.TYPE_INT_ARGB
            );

            PixelReader lector = imagenQR.getPixelReader();

            for (int y = 0; y < alto; y++) {

                for (int x = 0; x < ancho; x++) {

                    imagen.setRGB(
                            x,
                            y,
                            lector.getArgb(x, y)
                    );
                }
            }

            ImageIO.write(imagen, "png", archivo);

            mostrarAlerta(
                    Alert.AlertType.INFORMATION,
                    "QR descargado",
                    "La credencial de "
                            + persona.getNombre()
                            + " se guardó correctamente en:\n"
                            + archivo.getAbsolutePath()
            );

        } catch (Exception e) {

            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error al descargar",
                    "No fue posible guardar el código QR."
            );

            e.printStackTrace();
        }
    }


    // =========================================
    // REGISTRO FACIAL
    // =========================================

    @FXML
    private void handleRegistrarRostro() {

        Persona personaSeleccionada =
                tablaPersonas.getSelectionModel().getSelectedItem();

        if (personaSeleccionada == null) {

            mostrarAlerta(
                    Alert.AlertType.WARNING,
                    "Selección requerida",
                    "Selecciona una persona de la tabla."
            );

            return;
        }

        registrarRostro(personaSeleccionada);
    }


    private void registrarRostro(Persona persona) {

        Alert confirmacion = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmacion.setTitle("Registro facial");

        confirmacion.setHeaderText(
                "¿Deseas registrar el rostro de "
                        + persona.getNombre() + "?"
        );

        confirmacion.setContentText(
                "Se capturarán 20 muestras temporales del rostro. "
                        + "Las imágenes no se guardarán como fotografías."
        );

        Optional<ButtonType> respuesta =
                confirmacion.showAndWait();

        if (respuesta.isEmpty()
                || respuesta.get() != ButtonType.OK) {

            return;
        }

        try {

            reconocimientoFacialService.registrarRostro(
                    persona.getId()
            );

            mostrarAlerta(
                    Alert.AlertType.INFORMATION,
                    "Registro facial exitoso",
                    "El rostro quedó registrado para "
                            + persona.getNombre()
                            + ". Ya puedes probar el reconocimiento."
            );

        } catch (Exception e) {

            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error en el registro facial",
                    e.getMessage() == null
                            ? "No fue posible registrar el rostro."
                            : e.getMessage()
            );

            e.printStackTrace();
        }
    }


    // =========================================
    // PRUEBA DE RECONOCIMIENTO FACIAL
    // =========================================

    @FXML
    private void handleProbarReconocimiento() {

        try {

            int personaId =
                    reconocimientoFacialService.reconocerRostro();

            if (personaId == -1) {

                mostrarAlerta(
                        Alert.AlertType.WARNING,
                        "Rostro no reconocido",
                        "No se pudo identificar el rostro."
                );

                return;
            }

            List<Persona> personas =
                    personaService.listarPersonas(usuario);

            Optional<Persona> personaEncontrada = personas.stream()
                    .filter(persona -> persona.getId() == personaId)
                    .findFirst();

            if (personaEncontrada.isEmpty()) {

                mostrarAlerta(
                        Alert.AlertType.WARNING,
                        "Persona no encontrada",
                        "El modelo reconoció el ID " + personaId
                                + ", pero no aparece en los registros disponibles."
                );

                return;
            }

            Persona persona = personaEncontrada.get();

            String estado = obtenerNombreEstado(
                    persona.getEstadoAccesoId()
            );

            String mensaje = "Persona identificada: "
                    + persona.getNombre()
                    + "\nDocumento: "
                    + persona.getDocumentoIdentidad()
                    + "\nEstado de acceso: "
                    + estado
                    + "\n\nLa identificación facial no autoriza "
                    + "automáticamente una entrada. SICA debe verificar "
                    + "las reglas y aprobaciones correspondientes.";

            mostrarAlerta(
                    Alert.AlertType.INFORMATION,
                    "Reconocimiento facial",
                    mensaje
            );

        } catch (Exception e) {

            mostrarAlerta(
                    Alert.AlertType.ERROR,
                    "Error de reconocimiento",
                    e.getMessage() == null
                            ? "No fue posible realizar el reconocimiento."
                            : e.getMessage()
            );

            e.printStackTrace();
        }
    }


    // =========================================
    // REGISTRAR EMPRESA DESDE EL FORMULARIO
    // =========================================

    private void handleOtraEmpresa(ComboBox<Empresa> cbEmpresa) {

        Dialog<Empresa> dialog = new Dialog<>();

        dialog.setTitle("Registrar empresa");
        dialog.setHeaderText("Agregar una empresa nueva");

        ButtonType guardar = new ButtonType(
                "Guardar empresa",
                ButtonBar.ButtonData.OK_DONE
        );

        ButtonType cancelar = new ButtonType(
                "Cancelar",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                guardar,
                cancelar
        );

        TextField txtNombreEmpresa = new TextField();
        txtNombreEmpresa.setPromptText("Nombre de la empresa");

        TextField txtContacto = new TextField();
        txtContacto.setPromptText("Nombre del contacto principal");

        GridPane formulario = new GridPane();

        formulario.setHgap(10);
        formulario.setVgap(12);
        formulario.setPadding(new Insets(20));

        formulario.add(new Label("Empresa:"), 0, 0);
        formulario.add(txtNombreEmpresa, 1, 0);

        formulario.add(new Label("Contacto:"), 0, 1);
        formulario.add(txtContacto, 1, 1);

        dialog.getDialogPane().setContent(formulario);

        Button botonGuardar = (Button)
                dialog.getDialogPane().lookupButton(guardar);

        botonGuardar.addEventFilter(
                ActionEvent.ACTION,
                evento -> {

                    if (txtNombreEmpresa.getText() == null
                            || txtNombreEmpresa.getText().isBlank()) {

                        mostrarAlerta(
                                Alert.AlertType.WARNING,
                                "Nombre requerido",
                                "Escribe el nombre de la empresa."
                        );

                        evento.consume();
                    }
                }
        );

        dialog.setResultConverter(boton -> {

            if (boton == guardar) {

                return new Empresa(
                        0,
                        txtNombreEmpresa.getText().trim(),
                        txtContacto.getText().trim()
                );
            }

            return null;
        });

        Optional<Empresa> resultado = dialog.showAndWait();

        resultado.ifPresent(empresa -> {

            try {

                empresaService.crearEmpresa(empresa, usuario);

                int nuevoId = empresa.getId();

                cargarEmpresasDisponibles();

                cbEmpresa.getItems().setAll(empresasDisponibles);

                for (Empresa empresaCargada : empresasDisponibles) {

                    if (empresaCargada.getId() == nuevoId) {

                        cbEmpresa.setValue(empresaCargada);
                        break;
                    }
                }

                mostrarAlerta(
                        Alert.AlertType.INFORMATION,
                        "Empresa registrada",
                        "La empresa se creó y quedó seleccionada."
                );

            } catch (SecurityException e) {

                mostrarAlerta(
                        Alert.AlertType.WARNING,
                        "Acceso denegado",
                        "Tu usuario no tiene permiso para crear empresas."
                );

            } catch (IllegalArgumentException e) {

                mostrarAlerta(
                        Alert.AlertType.WARNING,
                        "Datos inválidos",
                        e.getMessage()
                );

            } catch (SQLException e) {

                mostrarAlerta(
                        Alert.AlertType.ERROR,
                        "Error de base de datos",
                        "No fue posible registrar la empresa."
                );

                e.printStackTrace();
            }
        });
    }


    // =========================================
    // EDITAR PERSONA
    // =========================================

    @FXML
    private void handleEditarPersona() {

        Persona personaSeleccionada =
                tablaPersonas.getSelectionModel().getSelectedItem();

        if (personaSeleccionada == null) {

            mostrarAlerta(
                    Alert.AlertType.WARNING,
                    "Selección requerida",
                    "Selecciona una persona de la tabla."
            );

            return;
        }

        Dialog<Persona> dialog = new Dialog<>();

        dialog.setTitle("Editar persona");

        dialog.setHeaderText(
                "Modificar información de la persona"
        );

        ButtonType guardar = new ButtonType(
                "Guardar cambios",
                ButtonBar.ButtonData.OK_DONE
        );

        ButtonType cancelar = new ButtonType(
                "Cancelar",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                guardar,
                cancelar
        );

        TextField txtNombre = new TextField(
                personaSeleccionada.getNombre()
        );

        TextField txtDocumento = new TextField(
                personaSeleccionada.getDocumentoIdentidad()
        );

        ComboBox<String> cbTipo = new ComboBox<>(
                FXCollections.observableArrayList(
                        "Trabajador",
                        "Invitado"
                )
        );

        cbTipo.setValue(
                personaSeleccionada.getTipoPersona()
        );

        ComboBox<Empresa> cbEmpresa = crearComboEmpresas();

        for (Empresa empresa : empresasDisponibles) {

            if (personaSeleccionada.getEmpresaId() != null
                    && empresa.getId()
                    == personaSeleccionada.getEmpresaId()) {

                cbEmpresa.setValue(empresa);
                break;
            }
        }

        ComboBox<String> cbEstado = crearComboEstados();

        cbEstado.setValue(
                obtenerNombreEstado(
                        personaSeleccionada.getEstadoAccesoId()
                )
        );

        GridPane formulario = new GridPane();

        formulario.setHgap(10);
        formulario.setVgap(12);
        formulario.setPadding(new Insets(20));

        formulario.add(new Label("Nombre:"), 0, 0);
        formulario.add(txtNombre, 1, 0);

        formulario.add(new Label("Documento:"), 0, 1);
        formulario.add(txtDocumento, 1, 1);

        formulario.add(new Label("Tipo:"), 0, 2);
        formulario.add(cbTipo, 1, 2);

        formulario.add(new Label("Empresa:"), 0, 3);
        formulario.add(cbEmpresa, 1, 3);

        formulario.add(new Label("Estado:"), 0, 4);
        formulario.add(cbEstado, 1, 4);

        dialog.getDialogPane().setContent(formulario);

        Button botonGuardar = (Button)
                dialog.getDialogPane().lookupButton(guardar);

        botonGuardar.addEventFilter(
                ActionEvent.ACTION,
                evento -> {

                    if (txtNombre.getText() == null
                            || txtNombre.getText().isBlank()
                            || txtDocumento.getText() == null
                            || txtDocumento.getText().isBlank()
                            || cbTipo.getValue() == null
                            || cbEstado.getValue() == null) {

                        mostrarAlerta(
                                Alert.AlertType.WARNING,
                                "Datos incompletos",
                                "Completa el nombre, documento, tipo y estado."
                        );

                        evento.consume();
                    }
                }
        );

        dialog.setResultConverter(boton -> {

            if (boton == guardar) {

                Empresa empresaSeleccionada =
                        cbEmpresa.getValue();

                Integer empresaId =
                        empresaSeleccionada == null
                                ? null
                                : empresaSeleccionada.getId();

                return new Persona(
                        personaSeleccionada.getId(),
                        txtNombre.getText().trim(),
                        txtDocumento.getText().trim(),
                        empresaId,
                        cbTipo.getValue(),
                        obtenerIdEstado(cbEstado.getValue()),
                        personaSeleccionada.getUrlFoto()
                );
            }

            return null;
        });

        Optional<Persona> resultado = dialog.showAndWait();

        resultado.ifPresent(persona -> {

            try {

                boolean actualizado =
                        personaService.actualizarPersona(
                                persona,
                                usuario
                        );

                if (actualizado) {

                    cargarPersonas();

                    mostrarAlerta(
                            Alert.AlertType.INFORMATION,
                            "Actualización exitosa",
                            "La persona se actualizó correctamente."
                    );

                } else {

                    mostrarAlerta(
                            Alert.AlertType.WARNING,
                            "Sin cambios",
                            "No se encontró la persona para actualizar."
                    );
                }

            } catch (SecurityException e) {

                mostrarAlerta(
                        Alert.AlertType.WARNING,
                        "Acceso denegado",
                        e.getMessage()
                );

            } catch (IllegalArgumentException e) {

                mostrarAlerta(
                        Alert.AlertType.WARNING,
                        "Datos inválidos",
                        e.getMessage()
                );

            } catch (SQLException e) {

                mostrarAlerta(
                        Alert.AlertType.ERROR,
                        "Error de base de datos",
                        "No fue posible actualizar la persona."
                );

                e.printStackTrace();
            }
        });
    }


    // =========================================
    // COMPONENTES AUXILIARES
    // =========================================

    private ComboBox<Empresa> crearComboEmpresas() {

        ComboBox<Empresa> combo = new ComboBox<>(
                FXCollections.observableArrayList(
                        empresasDisponibles
                )
        );

        combo.setPromptText("Sin empresa");

        combo.setConverter(new StringConverter<>() {

            @Override
            public String toString(Empresa empresa) {

                return empresa == null
                        ? ""
                        : empresa.getNombre();
            }

            @Override
            public Empresa fromString(String texto) {
                return null;
            }
        });

        return combo;
    }


    private ComboBox<String> crearComboEstados() {

        ComboBox<String> combo = new ComboBox<>(
                FXCollections.observableArrayList(
                        "Activo",
                        "Con Prohibición de Ingreso"
                )
        );

        combo.setPromptText("Selecciona el estado");
        combo.setValue("Activo");

        return combo;
    }


    private int obtenerIdEstado(String estado) {

        if ("Activo".equals(estado)) {
            return 1;
        }

        if ("Con Prohibición de Ingreso".equals(estado)) {
            return 2;
        }

        return 0;
    }


    private String obtenerNombreEstado(int estadoId) {

        if (estadoId == 1) {
            return "Activo";
        }

        if (estadoId == 2) {
            return "Con Prohibición de Ingreso";
        }

        return "Desconocido";
    }


    private String obtenerNombreEmpresa(Integer empresaId) {

        if (empresaId == null) {
            return "Sin empresa";
        }

        return nombresEmpresas.getOrDefault(
                empresaId,
                "No disponible"
        );
    }


    // =========================================
    // ALERTAS
    // =========================================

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
