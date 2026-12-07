package com.logistique.pricing;

import java.util.Objects;

/**
 * Adapter exposant {@link AncienCalculateur} derriere le contrat {@link PolitiqueTarifaire}.
 * Immuable (reference finale), donc thread-safe.
 */
public final class CalculateurAdapter implements PolitiqueTarifaire {

    private final AncienCalculateur ancienCalculateur;

    public CalculateurAdapter(AncienCalculateur ancienCalculateur) {
        this.ancienCalculateur = Objects.requireNonNull(
                ancienCalculateur, "L'ancien calculateur ne peut pas etre null");
    }

    @Override
    public double calculerCout(double distanceKm, double poidsKg) {
        int poidsGrammes = (int) Math.round(poidsKg * 1000.0);
        long prixCentimes = ancienCalculateur.prixCentimes(poidsGrammes, distanceKm);
        return prixCentimes / 100.0;
    }
}
