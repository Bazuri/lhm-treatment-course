package lhm.model;

import java.math.BigDecimal;

/** A surgical operation. Charged at its base price. */
public class Operation extends TreatmentItem {
    public Operation(String description, BigDecimal price) { super(description, price); }
}
