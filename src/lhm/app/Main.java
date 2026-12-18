package lhm.app;

import java.math.BigDecimal;
import java.time.LocalDate;
import lhm.billing.*;
import lhm.model.*;
import lhm.service.*;

/** Console demonstration of the use case, using seed data. */
public class Main {
    public static void main(String[] args) {
        TreatmentService service = new TreatmentService(new InMemoryCourseRepository(),
                (to, msg) -> System.out.println("   [notify " + to.getName() + "] " + msg));

        Client sara = new Client("C001", "Sara Khan", "Penicillin");
        Client james = new Client("C002", "James Cole");
        Practitioner patel = new Practitioner("P001", "Dr Patel", "Orthopaedics");
        Practitioner jones = new Practitioner("P002", "Dr Jones", "Anaesthetics");

        System.out.println("== 1. Sara requests a treatment course");
        String id = service.requestCourse(sara, patel, LocalDate.of(2026, 11, 2)).getId();

        System.out.println("== 2. Estimate agreed");
        service.agreeEstimate(id, money("5000"), LocalDate.of(2026, 12, 20));

        System.out.println("== 3. Team and items added");
        service.addPractitioner(id, jones);
        service.addItem(id, new Consultation("Initial consultation", money("200")));
        service.addItem(id, new Operation("Knee arthroscopy", money("3500")));
        service.addItem(id, new Medication("Ibuprofen", money("0.50"), 60));
        service.addItem(id, new ExternalService("MRI scan", money("600"), money("90")));

        System.out.println("== 4. Allergy check blocks an unsafe medicine");
        try {
            service.addItem(id, new Medication("Penicillin", money("1"), 20));
        } catch (RuleViolationException e) {
            System.out.println("   REJECTED: " + e.getMessage());
        }

        System.out.println("== 5. Duration changed, course cancelled, then restarted");
        service.changeExpectedEnd(id, LocalDate.of(2027, 1, 15));
        service.cancel(id);
        service.restart(id);

        System.out.println("== 6. Course completed, paid by insurer (10% surcharge)");
        service.complete(id, LocalDate.of(2027, 1, 10), new InsurancePolicy("Bupa", money("0.10")));

        System.out.println("== 7. A second client, self-pay");
        String id2 = service.requestCourse(james, jones, LocalDate.of(2026, 12, 1)).getId();
        service.agreeEstimate(id2, money("300"), LocalDate.of(2026, 12, 10));
        service.addItem(id2, new Consultation("Check-up", money("120")));
        service.complete(id2, LocalDate.of(2026, 12, 8), new SelfPay());

        System.out.println("== 8. Site manager requests the full list");
        for (TreatmentCourse c : service.listAll()) {
            System.out.printf("   %s | %-10s | %-9s | estimate %s | final %s%n", c.getId(),
                    c.getClient().getName(), c.getStatus(), c.getEstimate(), c.getFinalCost());
        }
    }

    private static BigDecimal money(String value) { return new BigDecimal(value); }
}
