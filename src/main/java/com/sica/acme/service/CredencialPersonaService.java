package com.sica.acme.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.google.zxing.common.BitMatrix;
import com.sica.acme.model.Persona;
import com.sica.acme.model.Visita;
import com.sica.acme.model.ResultadoAccesoQR;
import com.sica.acme.repository.CredencialPersonaRepository;
import com.sica.acme.repository.PersonaRepositoryInterface;
import com.sica.acme.repository.VisitaRepositoryInterface;
import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

public class CredencialPersonaService {

    private static final String PREFIJO_QR = "SICA-PERSONA:";

    private final CredencialPersonaRepository credencialRepository;
    private final VisitaRepositoryInterface visitaRepository;
    private final PersonaRepositoryInterface personaRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    // Constructor utilizado para generar credenciales QR.
    public CredencialPersonaService(
            CredencialPersonaRepository credencialRepository) {

        this(credencialRepository, null, null);
    }

    // Constructor utilizado para validar accesos mediante QR.
    public CredencialPersonaService(
            CredencialPersonaRepository credencialRepository,
            VisitaRepositoryInterface visitaRepository) {

        this(credencialRepository, visitaRepository, null);
    }

    // Constructor utilizado para validar accesos mediante QR y rostro.
    public CredencialPersonaService(
            CredencialPersonaRepository credencialRepository,
            VisitaRepositoryInterface visitaRepository,
            PersonaRepositoryInterface personaRepository) {

        this.credencialRepository = credencialRepository;
        this.visitaRepository = visitaRepository;
        this.personaRepository = personaRepository;
    }

    public Image generarCredencial(int personaId) throws Exception {

        if (personaId <= 0) {
            throw new IllegalArgumentException(
                    "El ID de la persona no es válido."
            );
        }

        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        String token = HexFormat.of().formatHex(bytes);
        String contenidoQR = PREFIJO_QR + token;

        Map<EncodeHintType, Object> configuracion = Map.of(
                EncodeHintType.ERROR_CORRECTION,
                ErrorCorrectionLevel.H,
                EncodeHintType.MARGIN,
                2
        );

        BitMatrix matriz = new QRCodeWriter().encode(
                contenidoQR,
                BarcodeFormat.QR_CODE,
                300,
                300,
                configuracion
        );

        WritableImage imagenQR = new WritableImage(
                matriz.getWidth(),
                matriz.getHeight()
        );

        PixelWriter pixelWriter = imagenQR.getPixelWriter();

        for (int y = 0; y < matriz.getHeight(); y++) {
            for (int x = 0; x < matriz.getWidth(); x++) {

                int color = matriz.get(x, y)
                        ? 0xFF000000
                        : 0xFFFFFFFF;

                pixelWriter.setArgb(x, y, color);
            }
        }

        String tokenHash = generarHash(token);

        credencialRepository.guardar(personaId, tokenHash);

        return imagenQR;
    }

    public Optional<Persona> validarCredencial(String contenidoQR)
            throws Exception {

        if (contenidoQR == null
                || !contenidoQR.startsWith(PREFIJO_QR)) {
            return Optional.empty();
        }

        String token = contenidoQR.substring(PREFIJO_QR.length());

        if (!token.matches("[0-9a-fA-F]{64}")) {
            return Optional.empty();
        }

        String tokenHash = generarHash(token);

        return credencialRepository.buscarPersonaPorTokenHash(tokenHash);
    }

    // Validación de acceso mediante código QR.
    public ResultadoAccesoQR validarAcceso(String contenidoQR)
            throws Exception {

        Persona persona = validarCredencial(contenidoQR)
                .orElseThrow(() -> new SecurityException(
                        "El código QR no es válido o está inactivo."
                ));

        return validarAccesoPersona(persona);
    }

    // Validación de acceso mediante una persona identificada por rostro.
    public ResultadoAccesoQR validarAccesoPorPersonaId(int personaId)
            throws Exception {

        if (personaId <= 0) {
            throw new IllegalArgumentException(
                    "El ID de la persona no es válido."
            );
        }

        if (personaRepository == null) {
            throw new IllegalStateException(
                    "No se configuró el repositorio de personas."
            );
        }

        Persona persona = personaRepository.buscarPorId(personaId)
                .orElseThrow(() -> new SecurityException(
                        "La persona reconocida no existe en el sistema."
                ));

        return validarAccesoPersona(persona);
    }

    // Reglas compartidas por QR y reconocimiento facial.
    private ResultadoAccesoQR validarAccesoPersona(Persona persona)
            throws Exception {

        if (persona.getEstadoAccesoId() != 1) {
            throw new SecurityException(
                    "La persona tiene prohibido el ingreso."
            );
        }

        // Los trabajadores no necesitan una visita.
        if ("Trabajador".equalsIgnoreCase(persona.getTipoPersona())) {
            return new ResultadoAccesoQR(persona, null);
        }

        // Validaciones para invitados.
        if ("Invitado".equalsIgnoreCase(persona.getTipoPersona())) {

            if (visitaRepository == null) {
                throw new IllegalStateException(
                        "No se configuró el servicio de visitas."
                );
            }

            // Primero comprobar si el invitado ya está dentro.
            Optional<Visita> visitaDentro =
                    visitaRepository.buscarVisitaDentroPorPersona(
                            persona.getId()
                    );

            if (visitaDentro.isPresent()) {
                return new ResultadoAccesoQR(
                        persona,
                        visitaDentro.get()
                );
            }

            // Si no está dentro, buscar una visita aprobada para hoy.
            Visita visitaAprobada = visitaRepository
                    .buscarVisitaAprobadaPorPersonaYFecha(
                            persona.getId(),
                            LocalDate.now()
                    )
                    .orElseThrow(() -> new SecurityException(
                            "El invitado no tiene una visita aprobada para hoy."
                    ));

            return new ResultadoAccesoQR(persona, visitaAprobada);
        }

        throw new SecurityException(
                "El tipo de persona no está autorizado."
        );
    }

    private String generarHash(String token) throws Exception {

        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        byte[] hash = digest.digest(
                token.getBytes(StandardCharsets.UTF_8)
        );

        return HexFormat.of().formatHex(hash);
    }
}
