package lhm.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lhm.billing.Payer;
import lhm.model.*;

/**
 * Controller for the use case. Coordinates the domain model, the repository
 * and the notifier. Dependencies are injected through the constructor.
 */
public class TreatmentService {
    private final CourseRepository repository;
    private final Notifier notifier;
    private int nextId = 1;

    public TreatmentService(CourseRepository repository, Notifier notifier) {
        this.repository = repository;
        this.notifier = notifier;
    }

    public TreatmentCourse requestCourse(Client client, Practitioner contact, LocalDate start) {
        TreatmentCourse c = new TreatmentCourse(String.format("TC%03d", nextId++),
                client, contact, start);
        repository.save(c);
        notifier.send(contact, "You have been allocated to " + c.getId());
        return c;
    }

    public void agreeEstimate(String id, BigDecimal amount, LocalDate expectedEnd) {
        TreatmentCourse c = get(id);
        c.agreeEstimate(amount, expectedEnd);
        repository.save(c);
        notifier.send(c.getClient(), id + " is active. Agreed estimate: GBP " + amount);
    }

    public void addItem(String id, TreatmentItem item) {
        TreatmentCourse c = get(id);
        c.addItem(item);
        repository.save(c);
    }

    public void addPractitioner(String id, Practitioner p) {
        TreatmentCourse c = get(id);
        c.addPractitioner(p);
        repository.save(c);
        notifier.send(p, "You have joined the team for " + id);
    }

    public void changeExpectedEnd(String id, LocalDate newEnd) {
        TreatmentCourse c = get(id);
        c.changeExpectedEnd(newEnd);
        repository.save(c);
        notifier.send(c.getClient(), id + " expected end date changed to " + newEnd);
    }

    public void cancel(String id) {
        TreatmentCourse c = get(id);
        c.cancel();
        repository.save(c);
        notifier.send(c.getClient(), id + " has been cancelled");
    }

    public void restart(String id) {
        TreatmentCourse c = get(id);
        c.restart();
        repository.save(c);
        notifier.send(c.getClient(), id + " restarted. Fee: GBP " + TreatmentCourse.RESTART_FEE);
    }

    /** Completes the course and returns the amount due from the chosen payer. */
    public BigDecimal complete(String id, LocalDate date, Payer payer) {
        RuleViolationException.check(payer != null, "BR11 pre: a payer is required");
        TreatmentCourse c = get(id);
        c.complete(date);
        repository.save(c);
        BigDecimal due = payer.amountDue(c.getFinalCost());
        notifier.send(c.getClient(), id + " completed. GBP " + due + " due from " + payer.name());
        return due;
    }

    /** Full list of treatment courses, as requested by the site manager. */
    public List<TreatmentCourse> listAll() { return repository.findAll(); }

    private TreatmentCourse get(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuleViolationException("No treatment course with id " + id));
    }
}
