package com.logistique.pricing;

/**
 * Tarification express : 10.0 DH de base + 0.12 DH/km + 2.0 DH/kg.
 * Sans etat, donc thread-safe.
 */
public final class TarifExpress implements PolitiqueTarifaire {

    @Override
    public double calculerCout(double distanceKm, double poidsKg) {
        return 10.0 + (0.12 * distanceKm) + (2.0 * poidsKg);
    }
}
