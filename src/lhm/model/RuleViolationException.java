package lhm.model;

/** Thrown when an OCL precondition, postcondition or invariant does not hold. */
public class RuleViolationException extends RuntimeException {
    public RuleViolationException(String message) { super(message); }

    /** Throws if the condition is false. */
    public static void check(boolean condition, String rule) {
        if (!condition) throw new RuleViolationException(rule);
    }
}
