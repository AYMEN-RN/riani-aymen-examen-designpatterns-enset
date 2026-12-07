package com.logistique.builder;

import com.logistique.model.troncon.OptionManutentionSpeciale;
import com.logistique.model.troncon.OptionSuiviRenforce;
import com.logistique.model.troncon.Troncon;

/**
 * Options cumulables applicables a un troncon lors de sa construction.
 */
public enum OptionTroncon {

    SUIVI_RENFORCE {
        @Override
        public Troncon appliquer(Troncon troncon) {
            return new OptionSuiviRenforce(troncon);
        }
    },

    MANUTENTION_SPECIALE {
        @Override
        public Troncon appliquer(Troncon troncon) {
            return new OptionManutentionSpeciale(troncon);
        }
    };

    public abstract Troncon appliquer(Troncon troncon);
}
