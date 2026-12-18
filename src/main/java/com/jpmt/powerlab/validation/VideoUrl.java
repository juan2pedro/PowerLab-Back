package com.jpmt.powerlab.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.*;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Enlace de video valido: null/vacio (opcional), o una URL https de un
 * dominio permitido (YouTube, Google Drive, Instagram, TikTok) con un
 * maximo de 500 caracteres. No se alojan ficheros; solo se guarda el enlace.
 */
@Documented
@Constraint(validatedBy = VideoUrlValidator.class)
@Target({FIELD, PARAMETER, RECORD_COMPONENT, ANNOTATION_TYPE})
@Retention(RUNTIME)
public @interface VideoUrl {
    String message() default "videoUrl must be an https link from YouTube, Google Drive, Instagram or TikTok";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
