package com.sica.acme.controller;

import com.sica.acme.model.Usuario;
import com.sica.acme.repository.IncidenteRepository;
import com.sica.acme.repository.PersonaRepository;
import com.sica.acme.repository.PermisoRepository;
import com.sica.acme.repository.VisitaRepository;
import com.sica.acme.service.PermisoService;
import com.sica.acme.service.ReporteService;
import com.sica.acme.service.ReporteService.Resumen;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ReporteController {

    // Reportes reales
    @FXML private Label lblTotalPersonas;
    @FXML private Label lblTrabajadores;
    @FXML private Label lblInvitados;
    @FXML private Label lblTotalVisitas;
    @FXML private Label lblTotalIncidentes;
    @FXML private Label lblDentroReal;
    @FXML private VBox contenedorEstados;

    // Centro de monitoreo DEMO
    @FXML private Label lblDemoDentro;
    @FXML private Label lblDemoEntradas;
    @FXML private Label lblDemoSalidas;
    @FXML private Label lblDemoDenegados;
    @FXML private Label lblEstadoSimulacion;
    @FXML private VBox contenedorActividad;
    @FXML private BarChart<String, Number> graficaMovimientos;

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

    // Datos independientes de la base de datos.
    private int personasDentroDemo = 4;
    private int entradasDemo = 12;
    private int salidasDemo = 8;
    private int denegadosDemo = 2;
    private int eventosGenerados = 0;

    private boolean siguienteEntrada = true;

    private final List<PersonaDemo> personasDemo = List.of(
            new PersonaDemo("Carlos Rodríguez", "Trabajador", "Empresa Alpha"),
            new PersonaDemo("Laura Martínez", "Trabajador", "Empresa Beta"),
            new PersonaDemo("Andrés Gómez", "Invitado", "Visitante"),
            new PersonaDemo("Valentina Pérez", "Trabajador", "Empresa Gamma"),
            new PersonaDemo("Daniel Torres", "Invitado", "Visitante"),
            new PersonaDemo("Santiago Ramírez", "Trabajador", "Empresa Alpha"),
            new PersonaDemo("Camila Herrera", "Invitado", "Visitante"),
            new PersonaDemo("Juan David Castro", "Trabajador", "Empresa Beta")
    );

    private final XYChart.Series<String, Number> serieMovimientos =
            new XYChart.Series<>();

    private Timeline simulacion;

    private final DateTimeFormatter formatoHora =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    @FXML
    private void initialize() {

        configurarGrafica();
        actualizarIndicadoresDemo();

        lblEstadoSimulacion.setText("SIMULACIÓN DETENIDA");
        lblEstadoSimulacion.getStyleClass().add("estado-simulacion-pausada");

        simulacion = new Timeline(
                new KeyFrame(
                        Duration.seconds(2.5),
                        evento -> generarEventoDemo()
                )
        );

        simulacion.setCycleCount(Timeline.INDEFINITE);
    }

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

            long personasDentro = resumen.getVisitasPorEstado()
                    .getOrDefault("Dentro", 0L);

            lblDentroReal.setText(
                    String.valueOf(personasDentro)
            );

            mostrarVisitasPorEstado(resumen.getVisitasPorEstado());

        } catch (SQLException | SecurityException e) {

            mostrarAlerta(
                    "Error al cargar reportes",
                    e.getMessage()
            );

        } catch (Exception e) {

            mostrarAlerta(
                    "Error inesperado",
                    "No fue posible cargar los reportes: " + e.getMessage()
            );
        }
    }

    private void mostrarVisitasPorEstado(
            java.util.Map<String, Long> visitasPorEstado
    ) {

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

    // -----------------------------------------------------
    // CENTRO DE MONITOREO DEMO
    // -----------------------------------------------------

    private void configurarGrafica() {

        serieMovimientos.setName("Movimientos");

        serieMovimientos.getData().add(
                new XYChart.Data<>("Entradas", entradasDemo)
        );

        serieMovimientos.getData().add(
                new XYChart.Data<>("Salidas", salidasDemo)
        );

        serieMovimientos.getData().add(
                new XYChart.Data<>("Denegados", denegadosDemo)
        );

        graficaMovimientos.getData().add(serieMovimientos);

        graficaMovimientos.setLegendVisible(false);
        graficaMovimientos.setAnimated(false);
    }

    @FXML
    private void handleIniciarSimulacion() {

        if (simulacion == null || simulacion.getStatus()
                == Timeline.Status.RUNNING) {
            return;
        }

        simulacion.play();

        lblEstadoSimulacion.setText("SIMULACIÓN EN VIVO");
        lblEstadoSimulacion.getStyleClass().remove(
                "estado-simulacion-pausada"
        );

        if (!lblEstadoSimulacion.getStyleClass().contains(
                "estado-simulacion-activa")) {
            lblEstadoSimulacion.getStyleClass().add(
                    "estado-simulacion-activa"
            );
        }
    }

    @FXML
    private void handlePausarSimulacion() {

        if (simulacion != null) {
            simulacion.pause();
        }

        lblEstadoSimulacion.setText("SIMULACIÓN PAUSADA");

        lblEstadoSimulacion.getStyleClass().remove(
                "estado-simulacion-activa"
        );

        if (!lblEstadoSimulacion.getStyleClass().contains(
                "estado-simulacion-pausada")) {
            lblEstadoSimulacion.getStyleClass().add(
                    "estado-simulacion-pausada"
            );
        }
    }

    @FXML
    private void handleReiniciarSimulacion() {

        if (simulacion != null) {
            simulacion.stop();
        }

        personasDentroDemo = 4;
        entradasDemo = 12;
        salidasDemo = 8;
        denegadosDemo = 2;
        eventosGenerados = 0;
        siguienteEntrada = true;

        contenedorActividad.getChildren().clear();

        serieMovimientos.getData().get(0).setYValue(entradasDemo);
        serieMovimientos.getData().get(1).setYValue(salidasDemo);
        serieMovimientos.getData().get(2).setYValue(denegadosDemo);

        actualizarIndicadoresDemo();

        lblEstadoSimulacion.setText("SIMULACIÓN DETENIDA");

        lblEstadoSimulacion.getStyleClass().remove(
                "estado-simulacion-activa"
        );

        if (!lblEstadoSimulacion.getStyleClass().contains(
                "estado-simulacion-pausada")) {
            lblEstadoSimulacion.getStyleClass().add(
                    "estado-simulacion-pausada"
            );
        }

        agregarActividad(
                "Sistema",
                "Centro de monitoreo reiniciado",
                "DEMO",
                "actividad-sistema"
        );
    }

    private void generarEventoDemo() {

        eventosGenerados++;

        PersonaDemo persona = personasDemo.get(
                (eventosGenerados - 1) % personasDemo.size()
        );

        String hora = LocalTime.now().format(formatoHora);

        // Simulamos un acceso denegado cada cinco eventos.
        if (eventosGenerados % 5 == 0) {

            denegadosDemo++;

            actualizarGrafica(2, denegadosDemo);

            agregarActividad(
                    persona.nombre(),
                    persona.empresa() + " · " + persona.tipo()
                            + " · " + hora,
                    "ACCESO DENEGADO",
                    "actividad-denegada"
            );

            actualizarIndicadoresDemo();
            return;
        }

        if (siguienteEntrada || personasDentroDemo == 0) {

            personasDentroDemo++;
            entradasDemo++;
            siguienteEntrada = false;

            actualizarGrafica(0, entradasDemo);

            agregarActividad(
                    persona.nombre(),
                    persona.empresa() + " · " + persona.tipo()
                            + " · " + hora,
                    "ENTRADA",
                    "actividad-entrada"
            );

        } else {

            personasDentroDemo--;
            salidasDemo++;
            siguienteEntrada = true;

            actualizarGrafica(1, salidasDemo);

            agregarActividad(
                    persona.nombre(),
                    persona.empresa() + " · " + persona.tipo()
                            + " · " + hora,
                    "SALIDA",
                    "actividad-salida"
            );
        }

        actualizarIndicadoresDemo();
    }

    private void actualizarIndicadoresDemo() {

        lblDemoDentro.setText(
                String.valueOf(personasDentroDemo)
        );

        lblDemoEntradas.setText(
                String.valueOf(entradasDemo)
        );

        lblDemoSalidas.setText(
                String.valueOf(salidasDemo)
        );

        lblDemoDenegados.setText(
                String.valueOf(denegadosDemo)
        );
    }

    private void actualizarGrafica(int indice, int cantidad) {

        serieMovimientos.getData()
                .get(indice)
                .setYValue(cantidad);
    }

    private void agregarActividad(
            String nombre,
            String detalle,
            String tipo,
            String estilo
    ) {

        Label etiqueta = new Label(
                tipo + "  ·  " + nombre + "\n" + detalle
        );

        etiqueta.setWrapText(true);
        etiqueta.getStyleClass().add("actividad-evento");
        etiqueta.getStyleClass().add(estilo);

        contenedorActividad.getChildren().add(0, etiqueta);

        // Conservamos solamente los últimos diez eventos.
        if (contenedorActividad.getChildren().size() > 10) {
            contenedorActividad.getChildren().remove(10);
        }
    }

    private void mostrarAlerta(String titulo, String mensaje) {

        Alert alerta = new Alert(Alert.AlertType.ERROR);

        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(
                mensaje == null ? "Error desconocido." : mensaje
        );

        alerta.showAndWait();
    }

    private record PersonaDemo(
            String nombre,
            String tipo,
            String empresa
    ) {
    }
}
