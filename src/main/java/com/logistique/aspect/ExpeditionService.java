package com.logistique.aspect;

import com.logistique.model.Expedition;
import com.logistique.model.troncon.Troncon;

public interface ExpeditionService {

    @SecuredOperation(role = "AGENT")
    void expedierColis(Expedition expedition);

    @SecuredOperation(role = "AGENT")
    void confirmerLivraisonColis(Expedition expedition);

    void modifierItineraire(Expedition expedition, Troncon troncon);

    double obtenirEstimation(Expedition expedition);
}
