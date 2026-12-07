package com.logistique.model.troncon;

import com.logistique.model.Site;
import com.logistique.pricing.PolitiqueTarifaire;

import java.util.Objects;

/**
 * Decorator abstrait : delegue tout le contrat au troncon decore.
 * Permet l'imbrication illimitee des options.
 */
public abstract class OptionTronconDecorator implements Troncon {

    protected final Troncon tronconDecore;

    protected OptionTronconDecorator(Troncon tronconDecore) {
        this.tronconDecore = Objects.requireNonNull(
                tronconDecore, "Le troncon decore ne peut pas etre null");
    }

    @Override
    public Site getDepart() {
        return tronconDecore.getDepart();
    }

    @Override
    public Site getArrivee() {
        return tronconDecore.getArrivee();
    }

    @Override
    public double getDistance() {
        return tronconDecore.getDistance();
    }

    @Override
    public void setPolitiqueTarifaire(PolitiqueTarifaire politique) {
        tronconDecore.setPolitiqueTarifaire(politique);
    }

    @Override
    public PolitiqueTarifaire getPolitiqueTarifaire() {
        return tronconDecore.getPolitiqueTarifaire();
    }
}
