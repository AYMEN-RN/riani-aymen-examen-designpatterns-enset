package com.logistique.state;

import com.logistique.model.Expedition;
import com.logistique.model.LogistiqueException;
import com.logistique.model.troncon.Troncon;

import java.util.Objects;

/**
 * Etat terminal : toute modification ou transition est interdite.
 */
public final class EtatLivree implements EtatExpedition {

    private static final String NOM = "LIVREE";

    private final Expedition expeditionAttendue;

    public EtatLivree(Expedition ctx) {
        this.expeditionAttendue = Objects.requireNonNull(ctx, "Le contexte ne peut pas etre null");
    }

    @Override
    public void ajouterTroncon(Expedition ctx, Troncon troncon) {
        verifierContexte(ctx);
        throw refus(ctx);
    }

    @Override
    public void retirerTroncon(Expedition ctx, int index) {
        verifierContexte(ctx);
        throw refus(ctx);
    }

    @Override
    public void expedier(Expedition ctx) {
        verifierContexte(ctx);
        throw refus(ctx);
    }

    @Override
    public void confirmerLivraison(Expedition ctx) {
        verifierContexte(ctx);
        throw refus(ctx);
    }

    @Override
    public String getNomEtat() {
        return NOM;
    }

    private static LogistiqueException refus(Expedition ctx) {
        return new LogistiqueException(
                "Operation impossible : l'expedition " + ctx.getId() + " est deja livree");
    }

    private void verifierContexte(Expedition ctx) {
        if (ctx != expeditionAttendue) {
            throw new LogistiqueException("Contexte d'expedition incoherent pour l'etat " + NOM);
        }
    }
}
