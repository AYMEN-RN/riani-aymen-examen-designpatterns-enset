package com.logistique.model;

import java.util.Objects;

/**
 * Site logistique identifie par un code unique.
 *
 * @param code code unique du site, non nul et non vide
 * @param nom  nom du site, non nul et non vide
 * @param type type du site, non nul
 */
public record Site(String code, String nom, TypeSite type) {

    public Site {
        code = requireText(code, "code");
        nom = requireText(nom, "nom");
        type = Objects.requireNonNull(type, "Le type du site ne peut pas etre null");
    }

    private static String requireText(String value, String field) {
        if (value == null) {
            throw new IllegalArgumentException("Le champ '" + field + "' ne peut pas etre null");
        }
        if (value.isBlank()) {
            throw new IllegalArgumentException("Le champ '" + field + "' ne peut pas etre vide");
        }
        return value;
    }
}
