package com.sica.acme.service;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public class LectorQRService {

    /**
     * Lee un código QR desde una imagen PNG, JPG o JPEG.
     *
     * @param archivo imagen seleccionada por el usuario.
     * @return contenido de texto almacenado en el QR.
     */
    public String leerCodigoQR(File archivo)
            throws IOException, NotFoundException {

        if (archivo == null || !archivo.isFile()) {
            throw new IOException(
                    "El archivo seleccionado no es válido."
            );
        }

        BufferedImage imagen = ImageIO.read(archivo);

        if (imagen == null) {
            throw new IOException(
                    "No fue posible interpretar la imagen seleccionada."
            );
        }

        BufferedImageLuminanceSource fuente =
                new BufferedImageLuminanceSource(imagen);

        BinaryBitmap bitmap = new BinaryBitmap(
                new HybridBinarizer(fuente)
        );

        Result resultado = new MultiFormatReader().decode(bitmap);

        return resultado.getText();
    }
}
