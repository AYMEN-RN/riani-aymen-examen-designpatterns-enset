package com.logistique.pricing;

/**
 * Calculateur historique (legacy) exprime en centimes.
 * Sans etat, donc thread-safe.
 */
public final class AncienCalculateur {

    /**
     * Calcule un prix en centimes.
     *
     * @param poidsGrammes poids en grammes
     * @param distanceKm   distance en kilometres
     * @return le prix en centimes
     */
    public long prixCentimes(int poidsGrammes, double distanceKm) {
        return (poidsGrammes * 2L) + Math.round(distanceKm * 10.0);
    }
}
