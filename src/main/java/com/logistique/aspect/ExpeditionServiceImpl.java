package com.logistique.aspect;

import com.logistique.model.Expedition;
import com.logistique.model.troncon.Troncon;

import java.util.Objects;

public class ExpeditionServiceImpl implements ExpeditionService {

    @Override
    public void expedierColis(Expedition expedition) {
        Objects.requireNonNull(expedition, "L'expedition ne peut pas etre null").expedier();
    }

    @Override
    public void confirmerLivraisonColis(Expedition expedition) {
        Objects.requireNonNull(expedition, "L'expedition ne peut pas etre null").confirmerLivraison();
    }

    @Override
    public void modifierItineraire(Expedition expedition, Troncon troncon) {
        Objects.requireNonNull(expedition, "L'expedition ne peut pas etre null")
                .ajouterTroncon(Objects.requireNonNull(troncon, "Le troncon ne peut pas etre null"));
    }

    @Override
    public double obtenirEstimation(Expedition expedition) {
        return Objects.requireNonNull(expedition, "L'expedition ne peut pas etre null")
                .estimerCout();
    }
}
