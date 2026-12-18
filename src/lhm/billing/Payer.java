package lhm.billing;

import java.math.BigDecimal;

/** Strategy interface: decides how much is payable for a given treatment cost. */
public interface Payer {
    String name();
    BigDecimal amountDue(BigDecimal treatmentCost);
}
