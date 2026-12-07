package com.logistique.model;

import com.logistique.model.troncon.Troncon;
import com.logistique.observer.ExpeditionObserver;
import com.logistique.state.EtatExpedition;
import com.logistique.state.EtatPreparation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Entite Expedition : contexte des patterns State et Observer.
 */
public class Expedition {

    private final String id;
    private final Colis colis;
    private final List<Troncon> troncons;
    private final List<ExpeditionObserver> observateurs;
    private EtatExpedition etat;

    public Expedition(String id, Colis colis) {
        if (id == null) {
            throw new IllegalArgumentException("L'identifiant de l'expedition ne peut pas etre null");
        }
        if (id.isBlank()) {
            throw new IllegalArgumentException("L'identifiant de l'expedition ne peut pas etre vide");
        }
        this.id = id;
        this.colis = Objects.requireNonNull(colis, "Le colis ne peut pas etre null");
        this.troncons = new ArrayList<>();
        this.observateurs = new CopyOnWriteArrayList<>();
        this.etat = new EtatPreparation(this);
    }

    public String getId() {
        return id;
    }

    public Colis getColis() {
        return colis;
    }

    public EtatExpedition getEtat() {
        return etat;
    }

    /**
     * Change l'etat de l'expedition et notifie tous les observateurs attaches.
     */
    public void setEtat(EtatExpedition nouvelEtat) {
        Objects.requireNonNull(nouvelEtat, "Le nouvel etat ne peut pas etre null");
        String ancienNom = etat == null ? "AUCUN" : etat.getNomEtat();
        this.etat = nouvelEtat;
        notifierObservateurs(
                "Transition " + ancienNom + " -> " + nouvelEtat.getNomEtat());
    }

    public List<Troncon> getTroncons() {
        return List.copyOf(troncons);
    }

    public void ajouterTroncon(Troncon troncon) {
        etat.ajouterTroncon(this, troncon);
    }

    public void retirerTroncon(int index) {
        etat.retirerTroncon(this, index);
    }

    public void expedier() {
        etat.expedier(this);
    }

    public void confirmerLivraison() {
        etat.confirmerLivraison(this);
    }

    /**
     * Verifie que l'itineraire est non vide et contigu.
     *
     * @throws LogistiqueException si l'itineraire est invalide
     */
    public void verifierItineraire() {
        if (troncons.isEmpty()) {
            throw new LogistiqueException(
                    "L'itineraire de l'expedition " + id + " est vide");
        }
        for (int i = 0; i < troncons.size() - 1; i++) {
            Troncon courant = troncons.get(i);
            Troncon suivant = troncons.get(i + 1);
            if (!Objects.equals(courant.getArrivee(), suivant.getDepart())) {
                throw new LogistiqueException(
                        "Itineraire non contigu a l'index " + i + " : arrivee "
                                + courant.getArrivee().code() + " != depart "
                                + suivant.getDepart().code());
            }
        }
    }

    /**
     * Calcule la somme des couts des troncons pour le poids du colis.
     */
    public double estimerCout() {
        verifierItineraire();
        double total = 0.0;
        for (Troncon troncon : troncons) {
            total += troncon.calculerCout(colis.poids());
        }
        return total;
    }

    public void attacher(ExpeditionObserver observateur) {
        observateurs.add(Objects.requireNonNull(observateur, "L'observateur ne peut pas etre null"));
    }

    public void detacher(ExpeditionObserver observateur) {
        observateurs.remove(observateur);
    }

    /**
     * Ajout interne utilise par le pattern State (EtatPreparation).
     */
    public void ajouterTronconInterne(Troncon troncon) {
        troncons.add(Objects.requireNonNull(troncon, "Le troncon ne peut pas etre null"));
    }

    /**
     * Retrait interne utilise par le pattern State (EtatPreparation).
     */
    public void retirerTronconInterne(int index) {
        if (index < 0 || index >= troncons.size()) {
            throw new LogistiqueException(
                    "Index de troncon invalide : " + index + " (taille = " + troncons.size() + ")");
        }
        troncons.remove(index);
    }

    private void notifierObservateurs(String message) {
        for (ExpeditionObserver observateur : observateurs) {
            observateur.actualiser(this, message);
        }
    }
}
