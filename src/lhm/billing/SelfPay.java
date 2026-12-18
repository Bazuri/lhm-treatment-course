package lhm.billing;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** The client pays the treatment cost directly, with no surcharge. */
public class SelfPay implements Payer {
    @Override public String name() { return "Self-pay"; }

    @Override public BigDecimal amountDue(BigDecimal cost) {
        return cost.setScale(2, RoundingMode.HALF_UP);
    }
}
