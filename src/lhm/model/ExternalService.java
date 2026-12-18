package lhm.model;

import java.math.BigDecimal;

/** A service bought from another hospital, which sets its own additional charge. */
public class ExternalService extends TreatmentItem {
    private final BigDecimal providerCharge;

    public ExternalService(String description, BigDecimal price, BigDecimal providerCharge) {
        super(description, price);
        RuleViolationException.check(providerCharge != null && providerCharge.signum() >= 0,
                "BR7: provider charge must not be negative");
        this.providerCharge = providerCharge;
    }

    @Override public BigDecimal cost() { return getBasePrice().add(providerCharge); }
}
