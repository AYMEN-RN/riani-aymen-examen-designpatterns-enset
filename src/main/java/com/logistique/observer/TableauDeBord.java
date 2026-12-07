package com.logistique.observer;

import com.logistique.model.Expedition;

import java.util.Objects;

/**
 * Observateur qui journalise les transitions d'etat sur la console.
 */
public final class TableauDeBord implements ExpeditionObserver {

    @Override
    public void actualiser(Expedition expedition, String message) {
        Objects.requireNonNull(expedition, "L'expedition ne peut pas etre null");
        String etat = expedition.getEtat() == null ? "INCONNU" : expedition.getEtat().getNomEtat();
        System.out.printf(
                "[TABLEAU DE BORD] Expedition %s | Etat : %s | %s%n",
                expedition.getId(), etat, message);
    }
}
