package lhm.model;

import static lhm.model.RuleViolationException.check;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * Aggregate root for the use case "Manage a Treatment Course".
 * State can only change through the methods below, and each method enforces
 * the OCL preconditions, postconditions and invariants that apply to it.
 */
public class TreatmentCourse {
    public static final BigDecimal RESTART_FEE = new BigDecimal("150.00");

    private final String id;
    private final Client client;
    private final LocalDate startDate;
    private final Set<Practitioner> team = new LinkedHashSet<>();
    private final List<TreatmentItem> items = new ArrayList<>();
    private Practitioner contact;
    private Status status = Status.REQUESTED;
    private BigDecimal estimate;
    private BigDecimal restartFees = BigDecimal.ZERO;
    private BigDecimal finalCost;
    private LocalDate expectedEnd;
    private LocalDate completionDate;

    public TreatmentCourse(String id, Client client, Practitioner contact, LocalDate startDate) {
        check(client != null, "BR1: a course belongs to exactly one client");
        check(contact != null, "BR1: a course has exactly one contact practitioner");
        this.id = id;
        this.client = client;
        this.contact = contact;
        this.startDate = Objects.requireNonNull(startDate);
        team.add(contact);
        checkInvariants();
    }

    /** BR3: the client accepts the estimate, which activates the course. */
    public void agreeEstimate(BigDecimal amount, LocalDate expectedEnd) {
        check(status == Status.REQUESTED, "BR3 pre: course must be REQUESTED");
        check(amount != null && amount.signum() > 0, "BR3 pre: estimate must be positive");
        check(expectedEnd != null && !expectedEnd.isBefore(startDate),
                "BR3 pre: expected end must not be before start date");
        this.estimate = amount;
        this.expectedEnd = expectedEnd;
        this.status = Status.ACTIVE;
        check(status == Status.ACTIVE && estimate.equals(amount), "BR3 post failed");
        checkInvariants();
    }

    /** BR4: items can be added only while active; medication is screened for allergies. */
    public void addItem(TreatmentItem item) {
        check(status == Status.ACTIVE, "BR4 pre: course must be ACTIVE");
        check(item != null, "BR4 pre: item is required");
        if (item instanceof Medication m) {
            check(!client.isAllergicTo(m.getSubstance()),
                    "BR5 pre: client is allergic to " + m.getSubstance());
        }
        int sizeAtPre = items.size();                 // OCL: items@pre->size()
        items.add(item);
        check(items.size() == sizeAtPre + 1 && items.contains(item), "BR4 post failed");
        checkInvariants();
    }

    /** BR2: further surgeons or consultants can join the team. */
    public void addPractitioner(Practitioner p) {
        check(isOpen(), "BR2 pre: course must be open");
        check(p != null && !team.contains(p), "BR2 pre: practitioner must be new to the team");
        team.add(p);
        check(team.contains(p), "BR2 post failed");
        checkInvariants();
    }

    /** BR6: the duration may change during treatment. */
    public void changeExpectedEnd(LocalDate newEnd) {
        check(status == Status.ACTIVE, "BR6 pre: course must be ACTIVE");
        check(newEnd != null && !newEnd.isBefore(startDate),
                "BR6 pre: expected end must not be before start date");
        this.expectedEnd = newEnd;
        check(expectedEnd.equals(newEnd), "BR6 post failed");
        checkInvariants();
    }

    /** BR8: an open course may be cancelled. */
    public void cancel() {
        check(isOpen(), "BR8 pre: only a REQUESTED or ACTIVE course can be cancelled");
        status = Status.CANCELLED;
        check(status == Status.CANCELLED, "BR8 post failed");
        checkInvariants();
    }

    /** BR9: restarting a cancelled course adds the restart fee. */
    public void restart() {
        check(status == Status.CANCELLED, "BR9 pre: course must be CANCELLED");
        check(estimate != null, "BR9 pre: course must have had an agreed estimate");
        BigDecimal feesAtPre = restartFees;           // OCL: restartFees@pre
        restartFees = restartFees.add(RESTART_FEE);
        status = Status.ACTIVE;
        check(restartFees.compareTo(feesAtPre.add(RESTART_FEE)) == 0, "BR9 post failed");
        checkInvariants();
    }

    /** BR10: completing a course records the final cost and completion date. */
    public void complete(LocalDate date) {
        check(status == Status.ACTIVE, "BR10 pre: course must be ACTIVE");
        check(!items.isEmpty(), "BR10 pre: course must contain at least one item");
        check(date != null && !date.isBefore(startDate),
                "BR10 pre: completion date must not be before start date");
        finalCost = currentCost();
        completionDate = date;
        status = Status.COMPLETED;
        check(finalCost.compareTo(currentCost()) == 0, "BR10 post failed");
        checkInvariants();
    }

    /** Sum of all item costs plus any restart fees (OCL derived query). */
    public BigDecimal currentCost() {
        return items.stream().map(TreatmentItem::cost).reduce(restartFees, BigDecimal::add);
    }

    /** Class invariants: must hold after every public operation. */
    private void checkInvariants() {
        check(!team.isEmpty() && team.contains(contact),
                "BR2 inv: team is 1..* and includes the contact practitioner");
        check(status != Status.ACTIVE || estimate != null,
                "BR3 inv: an ACTIVE course has an agreed estimate");
        check(status != Status.COMPLETED || (finalCost != null && completionDate != null),
                "BR10 inv: a COMPLETED course has a final cost and completion date");
    }

    private boolean isOpen() { return status == Status.REQUESTED || status == Status.ACTIVE; }

    public String getId() { return id; }
    public Client getClient() { return client; }
    public Practitioner getContact() { return contact; }
    public Status getStatus() { return status; }
    public BigDecimal getEstimate() { return estimate; }
    public BigDecimal getFinalCost() { return finalCost; }
    public LocalDate getExpectedEnd() { return expectedEnd; }
    public LocalDate getCompletionDate() { return completionDate; }
    public Set<Practitioner> getTeam() { return Collections.unmodifiableSet(team); }
    public List<TreatmentItem> getItems() { return Collections.unmodifiableList(items); }
}
