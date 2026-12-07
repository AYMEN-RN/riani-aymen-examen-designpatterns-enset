package com.logistique.model;

/**
 * Colis transporte entre les sites logistiques.
 *
 * @param reference reference unique du colis, non nulle et non vide
 * @param poids     poids du colis en kilogrammes, strictement positif
 */
public record Colis(String reference, double poids) {

    public Colis {
        if (reference == null) {
            throw new IllegalArgumentException("La reference du colis ne peut pas etre null");
        }
        if (reference.isBlank()) {
            throw new IllegalArgumentException("La reference du colis ne peut pas etre vide");
        }
        if (Double.isNaN(poids) || Double.isInfinite(poids)) {
            throw new IllegalArgumentException("Le poids du colis doit etre un nombre fini");
        }
        if (poids <= 0.0) {
            throw new IllegalArgumentException("Le poids du colis doit etre strictement positif");
        }
    }
}
