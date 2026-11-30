package com.sica.acme.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import javafx.scene.image.Image;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;

public class CodigoQRService {
    // Generar código QR para una visita
    public Image generarQR(int visitaId) throws Exception {
        if (visitaId <= 0) {
            throw new IllegalArgumentException(
                    "El identificador de la visita no es válido."
            );
        }
        // El QR identifica la visita
        String contenido = "SICA-VISITA:" + visitaId;
        // Configuración del código QR
        Map<EncodeHintType, Object> configuracion =
                new HashMap<>();
        configuracion.put(
                EncodeHintType.ERROR_CORRECTION,
                ErrorCorrectionLevel.H
        );
        configuracion.put(
                EncodeHintType.MARGIN,
                2
        );
        // Crear el código QR
        QRCodeWriter escritor = new QRCodeWriter();

        BitMatrix matriz = escritor.encode(
                contenido,
                BarcodeFormat.QR_CODE,
                300,
                300,
                configuracion
        );

        // Convertir el QR a imagen PNG
        try (ByteArrayOutputStream salida =
                     new ByteArrayOutputStream()) {

            MatrixToImageWriter.writeToStream(
                    matriz,
                    "PNG",
                    salida
            );

            return new Image(
                    new ByteArrayInputStream(
                            salida.toByteArray()
                    )
            );
        }
    }
}
