package lhm.model;

import java.math.BigDecimal;

/** A consultation or check-up. Charged at its base price. */
public class Consultation extends TreatmentItem {
    public Consultation(String description, BigDecimal price) { super(description, price); }
}
