package com.logistique.model.troncon;

import com.logistique.model.Site;
import com.logistique.pricing.PolitiqueTarifaire;

import java.util.Objects;

/**
 * Troncon de base : delegue le calcul du cout a sa politique tarifaire.
 */
public class TronconBase implements Troncon {

    private final Site depart;
    private final Site arrivee;
    private final double distance;
    private volatile PolitiqueTarifaire politiqueTarifaire;

    public TronconBase(Site depart, Site arrivee, double distance, PolitiqueTarifaire politiqueTarifaire) {
        this.depart = Objects.requireNonNull(depart, "Le site de depart ne peut pas etre null");
        this.arrivee = Objects.requireNonNull(arrivee, "Le site d'arrivee ne peut pas etre null");
        if (Double.isNaN(distance) || Double.isInfinite(distance)) {
            throw new IllegalArgumentException("La distance doit etre un nombre fini");
        }
        if (distance <= 0.0) {
            throw new IllegalArgumentException("La distance doit etre strictement positive");
        }
        this.distance = distance;
        this.politiqueTarifaire = Objects.requireNonNull(
                politiqueTarifaire, "La politique tarifaire ne peut pas etre null");
    }

    @Override
    public Site getDepart() {
        return depart;
    }

    @Override
    public Site getArrivee() {
        return arrivee;
    }

    @Override
    public double getDistance() {
        return distance;
    }

    @Override
    public double calculerCout(double poidsKg) {
        return politiqueTarifaire.calculerCout(distance, poidsKg);
    }

    @Override
    public void setPolitiqueTarifaire(PolitiqueTarifaire politique) {
        this.politiqueTarifaire = Objects.requireNonNull(
                politique, "La politique tarifaire ne peut pas etre null");
    }

    @Override
    public PolitiqueTarifaire getPolitiqueTarifaire() {
        return politiqueTarifaire;
    }
}
