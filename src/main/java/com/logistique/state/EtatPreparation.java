package com.logistique.state;

import com.logistique.model.Expedition;
import com.logistique.model.LogistiqueException;
import com.logistique.model.troncon.Troncon;

import java.util.Objects;

/**
 * Etat initial : l'itineraire peut etre construit, puis l'expedition lancee.
 */
public final class EtatPreparation implements EtatExpedition {

    private static final String NOM = "PREPARATION";

    private final Expedition expeditionAttendue;

    public EtatPreparation(Expedition ctx) {
        this.expeditionAttendue = Objects.requireNonNull(ctx, "Le contexte ne peut pas etre null");
    }

    @Override
    public void ajouterTroncon(Expedition ctx, Troncon troncon) {
        verifierContexte(ctx);
        ctx.ajouterTronconInterne(Objects.requireNonNull(troncon, "Le troncon ne peut pas etre null"));
    }

    @Override
    public void retirerTroncon(Expedition ctx, int index) {
        verifierContexte(ctx);
        ctx.retirerTronconInterne(index);
    }

    @Override
    public void expedier(Expedition ctx) {
        verifierContexte(ctx);
        ctx.verifierItineraire();
        ctx.setEtat(new EtatEnTransit(ctx));
    }

    @Override
    public void confirmerLivraison(Expedition ctx) {
        verifierContexte(ctx);
        throw new LogistiqueException(
                "Impossible de confirmer la livraison : l'expedition " + ctx.getId() + " n'a pas encore ete expediee");
    }

    @Override
    public String getNomEtat() {
        return NOM;
    }

    private void verifierContexte(Expedition ctx) {
        if (ctx != expeditionAttendue) {
            throw new LogistiqueException("Contexte d'expedition incoherent pour l'etat " + NOM);
        }
    }
}
