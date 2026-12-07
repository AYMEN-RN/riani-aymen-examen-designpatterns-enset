package com.logistique.factory;

import com.logistique.builder.OptionTroncon;
import com.logistique.model.Site;
import com.logistique.model.troncon.Troncon;
import com.logistique.model.troncon.TronconBase;
import com.logistique.pricing.PolitiqueTarifaire;
import com.logistique.pricing.TarifStandard;

import java.util.Objects;

/**
 * Fabrique de troncons avec politique tarifaire par defaut.
 */
public final class TronconFactory {

    private static final PolitiqueTarifaire POLITIQUE_PAR_DEFAUT = new TarifStandard();

    private TronconFactory() {
    }

    public static Troncon creer(Site depart, Site arrivee, double distance) {
        return creer(depart, arrivee, distance, POLITIQUE_PAR_DEFAUT);
    }

    public static Troncon creer(Site depart, Site arrivee, double distance,
                                PolitiqueTarifaire politique) {
        Objects.requireNonNull(politique, "La politique tarifaire ne peut pas etre null");
        return new TronconBase(depart, arrivee, distance, politique);
    }

    public static Troncon creer(Site depart, Site arrivee, double distance,
                                PolitiqueTarifaire politique, OptionTroncon... options) {
        Troncon troncon = creer(depart, arrivee, distance, politique);
        if (options != null) {
            for (OptionTroncon option : options) {
                troncon = Objects.requireNonNull(option, "L'option ne peut pas etre null")
                        .appliquer(troncon);
            }
        }
        return troncon;
    }
}
