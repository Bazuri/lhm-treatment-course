package lhm;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lhm.billing.*;
import lhm.model.*;
import lhm.service.*;

/** Self-contained unit and integration tests. No external libraries needed. */
public class AllTests {
    static int passed = 0, failed = 0;

    // ---- seed / test data -------------------------------------------------
    static final LocalDate START = LocalDate.of(2026, 11, 2);
    static final LocalDate END = LocalDate.of(2026, 12, 20);
    static final Client SARA = new Client("C001", "Sara Khan", "Penicillin");
    static final Practitioner PATEL = new Practitioner("P001", "Dr Patel", "Orthopaedics");
    static final Practitioner JONES = new Practitioner("P002", "Dr Jones", "Anaesthetics");

    static BigDecimal gbp(String v) { return new BigDecimal(v); }
    static TreatmentCourse requested() { return new TreatmentCourse("T1", SARA, PATEL, START); }
    static TreatmentCourse active() {
        TreatmentCourse c = requested();
        c.agreeEstimate(gbp("5000"), END);
        return c;
    }
    static TreatmentCourse completed() {
        TreatmentCourse c = active();
        c.addItem(new Operation("Knee", gbp("3500")));
        c.complete(END);
        return c;
    }

    // ---- tiny assertion helpers ------------------------------------------
    static void ok(String name, boolean condition) {
        if (condition) passed++; else failed++;
        System.out.println((condition ? "  PASS  " : "  FAIL  ") + name);
    }
    static void rejects(String name, Runnable action) {
        boolean thrown = false;
        try { action.run(); } catch (RuleViolationException e) { thrown = true; }
        ok(name, thrown);
    }
    static void throwsType(String name, Class<? extends RuntimeException> type, Runnable action) {
        boolean matched = false;
        try { action.run(); } catch (RuntimeException e) { matched = type.isInstance(e); }
        ok(name, matched);
    }
    static boolean same(BigDecimal a, String b) { return a != null && a.compareTo(gbp(b)) == 0; }

    public static void main(String[] args) {
        System.out.println("BR1-BR2  Client, contact and team");
        rejects("T01 course without a client is rejected", () -> new TreatmentCourse("X", null, PATEL, START));
        rejects("T02 course without a contact is rejected", () -> new TreatmentCourse("X", SARA, null, START));
        ok("T03 contact is automatically in the team", requested().getTeam().contains(PATEL));
        TreatmentCourse t = requested(); t.addPractitioner(JONES);
        ok("T04 a second practitioner can join", t.getTeam().size() == 2);
        rejects("T05 the same practitioner cannot join twice", () -> requested().addPractitioner(PATEL));

        System.out.println("BR3  Agree estimate");
        ok("T06 new course starts as REQUESTED", requested().getStatus() == Status.REQUESTED);
        ok("T07 agreeing the estimate activates it", active().getStatus() == Status.ACTIVE);
        rejects("T08 zero estimate is rejected", () -> requested().agreeEstimate(gbp("0"), END));
        rejects("T09 end before start is rejected", () -> requested().agreeEstimate(gbp("10"), START.minusDays(1)));
        rejects("T10 estimate cannot be agreed twice", () -> active().agreeEstimate(gbp("10"), END));

        System.out.println("BR4-BR5  Items and allergies");
        rejects("T11 item on a REQUESTED course is rejected", () -> requested().addItem(new Operation("x", gbp("1"))));
        t = active(); t.addItem(new Operation("x", gbp("1")));
        ok("T12 adding an item increases size by one", t.getItems().size() == 1);
        rejects("T13 medicine the client is allergic to is rejected", () -> active().addItem(new Medication("Penicillin", gbp("1"), 5)));
        rejects("T14 allergy check ignores letter case", () -> active().addItem(new Medication("penicillin", gbp("1"), 5)));

        System.out.println("BR6  Change duration");
        t = active(); t.changeExpectedEnd(END.plusDays(30));
        ok("T15 end date can be extended while ACTIVE", t.getExpectedEnd().equals(END.plusDays(30)));
        rejects("T16 end date cannot change once COMPLETED", () -> completed().changeExpectedEnd(END.plusDays(1)));

        System.out.println("BR7  Prices and polymorphic cost");
        rejects("T17 negative price is rejected", () -> new Operation("x", gbp("-1")));
        rejects("T18 zero quantity is rejected", () -> new Medication("x", gbp("1"), 0));
        rejects("T19 negative provider charge is rejected", () -> new ExternalService("x", gbp("1"), gbp("-1")));
        ok("T20 medication cost = unit price x quantity", same(new Medication("Ibuprofen", gbp("0.50"), 60).cost(), "30"));
        ok("T21 external cost includes provider charge", same(new ExternalService("MRI", gbp("600"), gbp("90")).cost(), "690"));

        System.out.println("BR8-BR9  Cancel and restart");
        t = active(); t.cancel();
        ok("T22 an ACTIVE course can be cancelled", t.getStatus() == Status.CANCELLED);
        rejects("T23 a COMPLETED course cannot be cancelled", () -> completed().cancel());
        t.restart();
        ok("T24 a CANCELLED course can be restarted", t.getStatus() == Status.ACTIVE);
        ok("T25 restart adds the 150 fee", same(t.currentCost(), "150"));
        t.cancel(); t.restart();
        ok("T26 a second restart adds the fee again", same(t.currentCost(), "300"));
        rejects("T27 an ACTIVE course cannot be restarted", () -> active().restart());
        TreatmentCourse never = requested(); never.cancel();
        rejects("T28 a course cancelled before agreement cannot restart", never::restart);

        System.out.println("BR10  Complete");
        rejects("T29 an empty course cannot be completed", () -> active().complete(END));
        t = active(); t.addItem(new Operation("x", gbp("10")));
        final TreatmentCourse early = t;
        rejects("T30 completion before start date is rejected", () -> early.complete(START.minusDays(1)));
        ok("T31 final cost is recorded", same(completed().getFinalCost(), "3500"));
        ok("T32 completion date is recorded", END.equals(completed().getCompletionDate()));
        rejects("T33 no items can be added after completion", () -> completed().addItem(new Operation("x", gbp("1"))));

        System.out.println("BR11  Payment strategies");
        ok("T34 self-pay has no surcharge", same(new SelfPay().amountDue(gbp("1000")), "1000"));
        ok("T35 insurer adds 10% surcharge", same(new InsurancePolicy("Bupa", gbp("0.10")).amountDue(gbp("1000")), "1100"));
        ok("T36 surcharge result rounds to pence", same(new InsurancePolicy("AXA", gbp("0.125")).amountDue(gbp("10.02")), "11.27"));
        rejects("T37 negative surcharge rate is rejected", () -> new InsurancePolicy("X", gbp("-0.1")));
        rejects("T38 surcharge rate above 100% is rejected", () -> new InsurancePolicy("X", gbp("1.5")));

        System.out.println("Integration  Service + repository + notifier + domain");
        List<String> sent = new ArrayList<>();
        TreatmentService s = new TreatmentService(new InMemoryCourseRepository(), (to, m) -> sent.add(m));
        String id = s.requestCourse(SARA, PATEL, START).getId();
        ok("T39 allocation notification is sent", sent.size() == 1 && sent.get(0).contains("allocated"));
        s.agreeEstimate(id, gbp("5000"), END);
        s.addItem(id, new Operation("Knee", gbp("3500")));
        s.cancel(id);
        s.restart(id);
        rejects("T40 missing payer is rejected", () -> s.complete(id, END, null));
        ok("T41 failed completion leaves the course ACTIVE", s.listAll().get(0).getStatus() == Status.ACTIVE);
        ok("T42 full workflow: (3500 + 150) + 10% = 4015", same(s.complete(id, END, new InsurancePolicy("Bupa", gbp("0.10"))), "4015"));
        s.requestCourse(SARA, JONES, START);
        ok("T43 site manager sees all courses", s.listAll().size() == 2);
        rejects("T44 unknown course id is rejected", () -> s.cancel("NOPE"));


        System.out.println("Extra  Every public method and every OCL constraint");
        final Class<UnsupportedOperationException> READONLY = UnsupportedOperationException.class;
        throwsType("T45 person with blank id is rejected", IllegalArgumentException.class, () -> new Client("", "Ann"));
        throwsType("T46 person with blank name is rejected", IllegalArgumentException.class, () -> new Client("C9", " "));
        ok("T47 getRole is polymorphic", SARA.getRole().equals("Client") && PATEL.getRole().equals("Practitioner (Orthopaedics)"));
        throwsType("T48 allergy list is read-only", READONLY, () -> SARA.getAllergies().add("Latex"));
        ok("T49 client is not allergic to an unrecorded substance", !SARA.isAllergicTo("Ibuprofen"));
        rejects("T50 duration cannot change on a REQUESTED course", () -> requested().changeExpectedEnd(END));
        rejects("T51 new end date before start is rejected", () -> active().changeExpectedEnd(START.minusDays(1)));
        TreatmentCourse x = active(); x.cancel();
        final TreatmentCourse cancelledCourse = x;
        rejects("T52 practitioner cannot join a CANCELLED course", () -> cancelledCourse.addPractitioner(JONES));
        rejects("T53 null practitioner is rejected", () -> requested().addPractitioner(null));
        throwsType("T54 item list is read-only", READONLY, () -> active().getItems().add(new Operation("x", gbp("1"))));
        throwsType("T55 team is read-only", READONLY, () -> requested().getTeam().add(JONES));
        x = requested(); x.cancel();
        ok("T56 a REQUESTED course can be cancelled", x.getStatus() == Status.CANCELLED);
        final TreatmentCourse alreadyCancelled = x;
        rejects("T57 a CANCELLED course cannot be cancelled again", alreadyCancelled::cancel);
        rejects("T58 a REQUESTED course cannot be completed", () -> requested().complete(END));
        rejects("T59 missing expected end date is rejected", () -> requested().agreeEstimate(gbp("10"), null));
        rejects("T60 negative estimate is rejected", () -> requested().agreeEstimate(gbp("-5"), END));
        x = active();
        ok("T61 estimate and expected end are stored", same(x.getEstimate(), "5000") && x.getExpectedEnd().equals(END));
        x = active();
        x.addItem(new Consultation("c", gbp("200")));
        x.addItem(new Medication("Ibuprofen", gbp("0.50"), 60));
        x.addItem(new ExternalService("MRI", gbp("600"), gbp("90")));
        ok("T62 mixed items total 200 + 30 + 690 = 920", same(x.currentCost(), "920"));
        x = active(); x.addItem(new Operation("Knee", gbp("3500"))); x.cancel(); x.restart(); x.complete(END);
        ok("T63 restarted course completes with fee: 3500 + 150", same(x.getFinalCost(), "3650"));
        x = active(); x.addItem(new Operation("x", gbp("1"))); x.complete(START);
        ok("T64 completion on the start date is allowed (boundary)", x.getStatus() == Status.COMPLETED);
        ok("T65 operation and consultation cost equal their base price",
                same(new Operation("o", gbp("3500")).cost(), "3500") && same(new Consultation("c", gbp("200")).cost(), "200"));
        InMemoryCourseRepository repo = new InMemoryCourseRepository();
        ok("T66 repository returns empty for an unknown id", repo.findById("none").isEmpty());
        TreatmentCourse saved = requested(); repo.save(saved);
        ok("T67 repository returns what was saved", repo.findById("T1").get() == saved && repo.findAll().size() == 1);

        List<String> log = new ArrayList<>();
        TreatmentService svc = new TreatmentService(new InMemoryCourseRepository(), (to, m) -> log.add(to.getName() + ": " + m));
        String sid = svc.requestCourse(SARA, PATEL, START).getId();
        log.clear(); svc.agreeEstimate(sid, gbp("5000"), END);
        ok("T68 agreeing the estimate notifies the client with the amount", log.size() == 1 && log.get(0).startsWith("Sara Khan") && log.get(0).contains("5000"));
        log.clear(); svc.addPractitioner(sid, JONES);
        ok("T69 adding a practitioner notifies them and joins the team", log.size() == 1 && log.get(0).startsWith("Dr Jones") && svc.listAll().get(0).getTeam().contains(JONES));
        log.clear(); svc.changeExpectedEnd(sid, END.plusDays(10));
        ok("T70 changing the end date notifies the client", log.size() == 1 && log.get(0).contains(END.plusDays(10).toString()));
        svc.addItem(sid, new Operation("Knee", gbp("3500")));
        log.clear(); svc.cancel(sid);
        ok("T71 cancelling notifies the client", log.size() == 1 && log.get(0).contains("cancelled"));
        log.clear(); svc.restart(sid);
        ok("T72 restarting notifies the client of the fee", log.size() == 1 && log.get(0).contains("150"));
        log.clear(); BigDecimal due = svc.complete(sid, END, new SelfPay());
        ok("T73 completing returns and announces the amount due", same(due, "3650") && log.get(0).contains("3650"));
        String sid2 = svc.requestCourse(SARA, JONES, START).getId();
        svc.agreeEstimate(sid2, gbp("100"), END);
        rejects("T74 allergy rule is enforced through the service", () -> svc.addItem(sid2, new Medication("Penicillin", gbp("1"), 1)));
        ok("T75 a rejected medicine is not stored", svc.listAll().get(1).getItems().isEmpty());
        rejects("T76 agreeEstimate on an unknown id is rejected", () -> svc.agreeEstimate("NOPE", gbp("1"), END));
        rejects("T77 complete on an unknown id is rejected", () -> svc.complete("NOPE", END, new SelfPay()));
        TreatmentCourse plain = requested();
        ok("T78 course exposes its id, client and contact", plain.getId().equals("T1") && plain.getClient() == SARA && plain.getContact() == PATEL);
        throwsType("T79 listAll returns a read-only copy", READONLY, () -> svc.listAll().add(requested()));

        System.out.printf("%n%d tests run, %d passed, %d failed%n", passed + failed, passed, failed);
        if (failed > 0) System.exit(1);
    }
}
