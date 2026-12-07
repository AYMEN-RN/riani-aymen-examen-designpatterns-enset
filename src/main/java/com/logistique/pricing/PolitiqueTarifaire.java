package com.logistique.pricing;

/**
 * Strategy de calcul des tarifs logistiques.
 */
@FunctionalInterface
public interface PolitiqueTarifaire {

    /**
     * Calcule le cout d'un envoi.
     *
     * @param distanceKm distance en kilometres
     * @param poidsKg    poids en kilogrammes
     * @return le cout en dirhams
     */
    double calculerCout(double distanceKm, double poidsKg);
}
