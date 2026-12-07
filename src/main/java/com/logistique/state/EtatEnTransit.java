package com.logistique.state;

import com.logistique.model.Expedition;
import com.logistique.model.LogistiqueException;
import com.logistique.model.troncon.Troncon;

import java.util.Objects;

/**
 * Etat en transit : itineraire fige, seule la confirmation de livraison est autorisee.
 */
public final class EtatEnTransit implements EtatExpedition {

    private static final String NOM = "EN_TRANSIT";

    private final Expedition expeditionAttendue;

    public EtatEnTransit(Expedition ctx) {
        this.expeditionAttendue = Objects.requireNonNull(ctx, "Le contexte ne peut pas etre null");
    }

    @Override
    public void ajouterTroncon(Expedition ctx, Troncon troncon) {
        verifierContexte(ctx);
        throw new LogistiqueException(
                "Impossible d'ajouter un troncon : l'expedition " + ctx.getId() + " est deja en transit");
    }

    @Override
    public void retirerTroncon(Expedition ctx, int index) {
        verifierContexte(ctx);
        throw new LogistiqueException(
                "Impossible de retirer un troncon : l'expedition " + ctx.getId() + " est deja en transit");
    }

    @Override
    public void expedier(Expedition ctx) {
        verifierContexte(ctx);
        throw new LogistiqueException(
                "Impossible d'expedier : l'expedition " + ctx.getId() + " est deja en transit");
    }

    @Override
    public void confirmerLivraison(Expedition ctx) {
        verifierContexte(ctx);
        ctx.setEtat(new EtatLivree(ctx));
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
