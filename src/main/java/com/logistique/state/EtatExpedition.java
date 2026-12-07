package com.logistique.state;

import com.logistique.model.Expedition;
import com.logistique.model.troncon.Troncon;

/**
 * State du pattern State : comportements dependant de l'etape courante de l'expedition.
 */
public interface EtatExpedition {

    void ajouterTroncon(Expedition ctx, Troncon troncon);

    void retirerTroncon(Expedition ctx, int index);

    void expedier(Expedition ctx);

    void confirmerLivraison(Expedition ctx);

    String getNomEtat();
}
