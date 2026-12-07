package com.logistique.observer;

import com.logistique.model.Expedition;

import java.util.Objects;

/**
 * Observateur qui notifie le client du statut courant de son expedition.
 */
public final class ServiceInformationClient implements ExpeditionObserver {

    @Override
    public void actualiser(Expedition expedition, String message) {
        Objects.requireNonNull(expedition, "L'expedition ne peut pas etre null");
        String etat = expedition.getEtat() == null ? "INCONNU" : expedition.getEtat().getNomEtat();
        System.out.printf(
                "[CLIENT] Votre expedition %s est au statut %s. %s%n",
                expedition.getId(), etat, message);
    }
}
