package lhm.model;

/** A member of clinical staff who can be allocated to a treatment course. */
public class Practitioner extends Person {
    private final String speciality;

    public Practitioner(String id, String name, String speciality) {
        super(id, name);
        this.speciality = speciality;
    }

    public String getSpeciality() { return speciality; }

    @Override public String getRole() { return "Practitioner (" + speciality + ")"; }
}
