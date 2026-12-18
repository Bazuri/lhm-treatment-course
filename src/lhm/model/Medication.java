package lhm.model;

import java.math.BigDecimal;

/** Medicine or tablets. Cost is the unit price multiplied by the quantity. */
public class Medication extends TreatmentItem {
    private final String substance;
    private final int quantity;

    public Medication(String substance, BigDecimal unitPrice, int quantity) {
        super(substance + " x" + quantity, unitPrice);
        RuleViolationException.check(quantity > 0, "BR7: quantity must be positive");
        this.substance = substance;
        this.quantity = quantity;
    }

    public String getSubstance() { return substance; }

    @Override public BigDecimal cost() {
        return getBasePrice().multiply(BigDecimal.valueOf(quantity));
    }
}
