package com.logistique.model.troncon;

/**
 * Option cumulable : suivi renforce (+3.0 DH).
 */
public final class OptionSuiviRenforce extends OptionTronconDecorator {

    private static final double SUPPLEMENT = 3.0;

    public OptionSuiviRenforce(Troncon tronconDecore) {
        super(tronconDecore);
    }

    @Override
    public double calculerCout(double poidsKg) {
        return tronconDecore.calculerCout(poidsKg) + SUPPLEMENT;
    }
}
