package com.logistique.model.troncon;

import com.logistique.model.Site;
import com.logistique.pricing.PolitiqueTarifaire;

/**
 * Component du pattern Decorator : un troncon entre deux sites.
 */
public interface Troncon {

    Site getDepart();

    Site getArrivee();

    double getDistance();

    double calculerCout(double poidsKg);

    void setPolitiqueTarifaire(PolitiqueTarifaire politique);

    PolitiqueTarifaire getPolitiqueTarifaire();
}
