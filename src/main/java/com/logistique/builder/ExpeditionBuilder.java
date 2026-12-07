package com.logistique.builder;

import com.logistique.factory.TronconFactory;
import com.logistique.model.Colis;
import com.logistique.model.Expedition;
import com.logistique.model.LogistiqueException;
import com.logistique.model.Site;
import com.logistique.model.troncon.Troncon;
import com.logistique.observer.ExpeditionObserver;
import com.logistique.pricing.PolitiqueTarifaire;
import com.logistique.pricing.TarifStandard;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Builder fluent de l'entite Expedition.
 */
public class ExpeditionBuilder {

    private static final AtomicInteger COMPTEUR = new AtomicInteger(0);

    private String id;
    private Colis colis;
    private final List<Troncon> etapes = new ArrayList<>();
    private final List<ExpeditionObserver> observateurs = new ArrayList<>();

    public ExpeditionBuilder avecId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'identifiant ne peut pas etre vide");
        }
        this.id = id.trim();
        return this;
    }

    public ExpeditionBuilder avecColis(String reference, double poids) {
        this.colis = new Colis(reference, poids);
        return this;
    }

    public ExpeditionBuilder avecColis(Colis colis) {
        this.colis = Objects.requireNonNull(colis, "Le colis ne peut pas etre null");
        return this;
    }

    public ExpeditionBuilder ajouterEtape(Site source, Site destination, double distance) {
        return ajouterEtape(source, destination, distance, new TarifStandard());
    }

    public ExpeditionBuilder ajouterEtape(Site source, Site destination, double distance,
                                          PolitiqueTarifaire politique) {
        return ajouterEtape(source, destination, distance, politique, new OptionTroncon[0]);
    }

    public ExpeditionBuilder ajouterEtape(Site source, Site destination, double distance,
                                          PolitiqueTarifaire politique,
                                          OptionTroncon... options) {
        Troncon troncon = TronconFactory.creer(source, destination, distance, politique, options);
        this.etapes.add(troncon);
        return this;
    }

    public ExpeditionBuilder avecObservateur(ExpeditionObserver observateur) {
        this.observateurs.add(Objects.requireNonNull(
                observateur, "L'observateur ne peut pas etre null"));
        return this;
    }

    public Expedition build() {
        if (colis == null) {
            throw new LogistiqueException("Un colis est obligatoire pour construire une expedition");
        }
        if (etapes.isEmpty()) {
            throw new LogistiqueException("L'itineraire doit contenir au moins un troncon");
        }

        Expedition expedition = new Expedition(
                id != null ? id : genererId(), colis);
        for (Troncon etape : etapes) {
            expedition.ajouterTroncon(etape);
        }
        expedition.verifierItineraire();
        for (ExpeditionObserver observateur : observateurs) {
            expedition.attacher(observateur);
        }
        return expedition;
    }

    private static String genererId() {
        return "EXP-" + String.format("%03d", COMPTEUR.incrementAndGet());
    }
}
