package com.sica.acme.service;

import com.sica.acme.repository.PersonaRostroRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.bytedeco.javacpp.IntPointer;
import org.bytedeco.opencv.opencv_core.Mat;
import org.bytedeco.opencv.opencv_core.MatVector;
import org.bytedeco.opencv.opencv_core.Rect;
import org.bytedeco.opencv.opencv_core.RectVector;
import org.bytedeco.opencv.opencv_core.Size;
import org.bytedeco.opencv.opencv_face.LBPHFaceRecognizer;
import org.bytedeco.opencv.opencv_objdetect.CascadeClassifier;
import org.bytedeco.opencv.opencv_videoio.VideoCapture;

import static org.bytedeco.opencv.global.opencv_highgui.destroyAllWindows;
import static org.bytedeco.opencv.global.opencv_highgui.imshow;
import static org.bytedeco.opencv.global.opencv_highgui.waitKey;
import static org.bytedeco.opencv.global.opencv_imgproc.COLOR_BGR2GRAY;
import static org.bytedeco.opencv.global.opencv_imgproc.cvtColor;
import static org.bytedeco.opencv.global.opencv_imgproc.equalizeHist;
import static org.bytedeco.opencv.global.opencv_imgproc.resize;
import static org.bytedeco.opencv.global.opencv_videoio.CAP_DSHOW;

public class ReconocimientoFacialService {

    private static final int TOTAL_MUESTRAS = 20;
    private static final int ANCHO_ROSTRO = 160;
    private static final int ALTO_ROSTRO = 160;

    // Umbral inicial para las pruebas. Puede necesitar ajustes.
    private static final double UMBRAL_RECONOCIMIENTO = 100.0;

    private static final Path RUTA_DETECTOR = Path.of(
            "src/main/resources/com/sica/acme/facial/haarcascade_frontalface_default.xml"
    );

    private static final Path RUTA_MODELO = Path.of(
            "data/rostros/modelo.yml"
    ).toAbsolutePath();

    private final PersonaRostroRepository rostroRepository;

    public ReconocimientoFacialService() {
        this.rostroRepository = new PersonaRostroRepository();
    }

    /**
     * Registra las muestras faciales de una persona y actualiza
     * el modelo compartido de reconocimiento.
     */
    public void registrarRostro(int personaId) throws Exception {

        if (personaId <= 0) {
            throw new IllegalArgumentException("El ID de la persona no es válido.");
        }

        List<Mat> muestras = capturarMuestras();

        if (muestras.size() < TOTAL_MUESTRAS) {
            throw new IllegalStateException(
                    "No se completó el registro facial."
            );
        }

        Files.createDirectories(RUTA_MODELO.getParent());

        MatVector imagenes = new MatVector(muestras.size());
        IntPointer etiquetasPointer = new IntPointer(muestras.size());

        for (int i = 0; i < muestras.size(); i++) {
            imagenes.put(i, muestras.get(i));
            etiquetasPointer.put(i, personaId);
        }

        // Las etiquetas identifican a cada persona mediante su persona_id.
        Mat etiquetas = new Mat(etiquetasPointer);

        LBPHFaceRecognizer reconocedor = LBPHFaceRecognizer.create(
                1,
                8,
                8,
                8,
                UMBRAL_RECONOCIMIENTO
        );

        if (Files.exists(RUTA_MODELO)) {
            reconocedor.read(RUTA_MODELO.toString());

            if (reconocedor.empty()) {
                reconocedor.train(imagenes, etiquetas);
            } else {
                // Agrega las nuevas muestras sin borrar las anteriores.
                reconocedor.update(imagenes, etiquetas);
            }
        } else {
            reconocedor.train(imagenes, etiquetas);
        }

        reconocedor.write(RUTA_MODELO.toString());

        // Guardamos la relación entre la persona y el modelo compartido.
        rostroRepository.registrarRostro(
                personaId,
                RUTA_MODELO.toString()
        );

        System.out.println("Registro facial completado para persona ID: " + personaId);
    }

    /**
     * Abre la cámara y captura 20 muestras válidas del rostro.
     * Las imágenes se mantienen temporalmente en memoria.
     */
    private List<Mat> capturarMuestras() throws Exception {

        if (!Files.exists(RUTA_DETECTOR)) {
            throw new IllegalStateException(
                    "No se encontró el archivo del detector facial."
            );
        }

        CascadeClassifier detector = new CascadeClassifier(
                RUTA_DETECTOR.toString()
        );

        if (detector.empty()) {
            throw new IllegalStateException(
                    "No se pudo cargar el detector facial."
            );
        }

        VideoCapture camara = new VideoCapture(0, CAP_DSHOW);

        if (!camara.isOpened()) {
            throw new IllegalStateException(
                    "No se pudo abrir la cámara."
            );
        }

        List<Mat> muestras = new ArrayList<>();

        Mat imagen = new Mat();
        Mat gris = new Mat();

        try {
            System.out.println("Iniciando registro facial.");
            System.out.println("Mira a la cámara y mueve ligeramente el rostro.");
            System.out.println("Se necesitan " + TOTAL_MUESTRAS + " muestras.");
            System.out.println("Presiona ESC para cancelar.");

            while (muestras.size() < TOTAL_MUESTRAS) {

                if (!camara.read(imagen) || imagen.empty()) {
                    continue;
                }

                cvtColor(imagen, gris, COLOR_BGR2GRAY);
                equalizeHist(gris, gris);

                RectVector rostros = new RectVector();

                detector.detectMultiScale(
                        gris,
                        rostros,
                        1.1,
                        6,
                        0,
                        new Size(80, 80),
                        new Size()
                );

                // Solo aceptamos una cara en la imagen.
                if (rostros.size() == 1) {

                    Rect rectangulo = rostros.get(0);
                    Mat rostro = new Mat(gris, rectangulo);
                    Mat rostroRedimensionado = new Mat();

                    resize(
                            rostro,
                            rostroRedimensionado,
                            new Size(ANCHO_ROSTRO, ALTO_ROSTRO)
                    );

                    muestras.add(rostroRedimensionado.clone());

                    System.out.println(
                            "Muestras capturadas: "
                            + muestras.size()
                            + "/"
                            + TOTAL_MUESTRAS
                    );
                }

                imshow("Registro facial SICA", imagen);

                int tecla = waitKey(1);

                if (tecla == 27) {
                    throw new IllegalStateException(
                            "Registro facial cancelado."
                    );
                }

                // Evita capturar muchas imágenes prácticamente idénticas.
                Thread.sleep(200);
            }

            return muestras;

        } finally {
            camara.release();
            destroyAllWindows();
        }
    }

    /**
     * Reconoce un rostro usando el modelo ya entrenado.
     *
     * @return persona_id reconocida, o -1 si no se reconoce.
     */
    public int reconocerRostro() throws Exception {

        if (!Files.exists(RUTA_MODELO)) {
            throw new IllegalStateException(
                    "Todavía no existe un modelo facial registrado."
            );
        }

        CascadeClassifier detector = new CascadeClassifier(
                RUTA_DETECTOR.toString()
        );

        if (detector.empty()) {
            throw new IllegalStateException(
                    "No se pudo cargar el detector facial."
            );
        }

        LBPHFaceRecognizer reconocedor = LBPHFaceRecognizer.create();
        reconocedor.read(RUTA_MODELO.toString());
        reconocedor.setThreshold(UMBRAL_RECONOCIMIENTO);

        VideoCapture camara = new VideoCapture(0, CAP_DSHOW);

        if (!camara.isOpened()) {
            throw new IllegalStateException(
                    "No se pudo abrir la cámara."
            );
        }

        Mat imagen = new Mat();
        Mat gris = new Mat();

        try {
            System.out.println("Buscando rostro...");
            System.out.println("Presiona ESC para cancelar.");

            while (true) {

                if (!camara.read(imagen) || imagen.empty()) {
                    continue;
                }

                cvtColor(imagen, gris, COLOR_BGR2GRAY);
                equalizeHist(gris, gris);

                RectVector rostros = new RectVector();

                detector.detectMultiScale(
                        gris,
                        rostros,
                        1.1,
                        6,
                        0,
                        new Size(80, 80),
                        new Size()
                );

                if (rostros.size() == 1) {

                    Rect rectangulo = rostros.get(0);
                    Mat rostro = new Mat(gris, rectangulo);
                    Mat rostroRedimensionado = new Mat();

                    resize(
                            rostro,
                            rostroRedimensionado,
                            new Size(ANCHO_ROSTRO, ALTO_ROSTRO)
                    );

                    int[] personaId = new int[1];
                    double[] distancia = new double[1];

                    reconocedor.predict(
                            rostroRedimensionado,
                            personaId,
                            distancia
                    );

                    System.out.println(
                            "Distancia de reconocimiento: " + distancia[0]
                    );

                    if (personaId[0] != -1) {
                        return personaId[0];
                    }
                }

                imshow("Reconocimiento facial SICA", imagen);

                if (waitKey(1) == 27) {
                    return -1;
                }
            }

        } finally {
            camara.release();
            destroyAllWindows();
        }
    }
}