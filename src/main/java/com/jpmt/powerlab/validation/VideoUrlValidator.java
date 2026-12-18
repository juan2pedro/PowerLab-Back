package com.jpmt.powerlab.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.net.URI;
import java.util.Set;

/**
 * Valida enlaces de video: solo https y solo dominios desde los que
 * el atleta sube sus videos o desde los que el coach enlaza la tecnica.
 * No se descarga ni resuelve nada: es una comprobacion de forma.
 */
public class VideoUrlValidator implements ConstraintValidator<VideoUrl, String> {

    private static final int MAX_LENGTH = 500;

    /** Dominios permitidos. Se aceptan ademas sus subdominios (www., m., ...). */
    private static final Set<String> ALLOWED_HOSTS = Set.of(
            "youtube.com",
            "youtu.be",
            "drive.google.com",
            "instagram.com",
            "tiktok.com"
    );

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        if (value.length() > MAX_LENGTH) {
            return false;
        }

        final URI uri;
        try {
            uri = URI.create(value.trim());
        } catch (IllegalArgumentException ex) {
            return false;
        }

        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
            return false;
        }

        final String host = uri.getHost().toLowerCase();
        return ALLOWED_HOSTS.stream()
                .anyMatch(allowed -> host.equals(allowed) || host.endsWith("." + allowed));
    }
}
