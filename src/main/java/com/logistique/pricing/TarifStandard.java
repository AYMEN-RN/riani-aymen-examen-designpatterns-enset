package com.logistique.pricing;

/**
 * Tarification standard : 5.0 DH de base + 0.08 DH/km + 1.50 DH/kg.
 * Sans etat, donc thread-safe.
 */
public final class TarifStandard implements PolitiqueTarifaire {

    @Override
    public double calculerCout(double distanceKm, double poidsKg) {
        return 5.0 + (0.08 * distanceKm) + (1.50 * poidsKg);
    }
}
