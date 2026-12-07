package com.logistique.observer;

import com.logistique.model.Expedition;

/**
 * Observer du pattern Observer : est notifie a chaque changement d'etat d'une expedition.
 */
@FunctionalInterface
public interface ExpeditionObserver {

    void actualiser(Expedition expedition, String message);
}
