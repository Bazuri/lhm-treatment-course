package lhm.billing;

import static lhm.model.RuleViolationException.check;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** An insurer pays the treatment cost plus the surcharge defined by the policy. */
public class InsurancePolicy implements Payer {
    private final String insurer;
    private final BigDecimal surchargeRate;

    public InsurancePolicy(String insurer, BigDecimal surchargeRate) {
        check(surchargeRate != null && surchargeRate.signum() >= 0
                && surchargeRate.compareTo(BigDecimal.ONE) <= 0,
                "BR11 inv: surcharge rate must be between 0 and 1");
        this.insurer = insurer;
        this.surchargeRate = surchargeRate;
    }

    @Override public String name() { return insurer; }

    @Override public BigDecimal amountDue(BigDecimal cost) {
        return cost.multiply(BigDecimal.ONE.add(surchargeRate)).setScale(2, RoundingMode.HALF_UP);
    }
}
