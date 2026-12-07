package com.logistique.model.troncon;

/**
 * Option cumulable : manutention speciale (+7.0 DH).
 */
public final class OptionManutentionSpeciale extends OptionTronconDecorator {

    private static final double SUPPLEMENT = 7.0;

    public OptionManutentionSpeciale(Troncon tronconDecore) {
        super(tronconDecore);
    }

    @Override
    public double calculerCout(double poidsKg) {
        return tronconDecore.calculerCout(poidsKg) + SUPPLEMENT;
    }
}
