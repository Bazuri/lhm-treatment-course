package lhm.model;

import java.math.BigDecimal;

/** Anything chargeable that can be part of a treatment course. */
public abstract class TreatmentItem {
    private final String description;
    private final BigDecimal basePrice;

    protected TreatmentItem(String description, BigDecimal basePrice) {
        // OCL BR7: basePrice >= 0
        RuleViolationException.check(basePrice != null && basePrice.signum() >= 0,
                "BR7: item price must not be negative");
        this.description = description;
        this.basePrice = basePrice;
    }

    public String getDescription() { return description; }
    public BigDecimal getBasePrice() { return basePrice; }

    /** Price charged to the course. Subclasses override this to apply their own rules. */
    public BigDecimal cost() { return basePrice; }
}
