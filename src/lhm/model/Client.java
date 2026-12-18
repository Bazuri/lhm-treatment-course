package lhm.model;

import java.util.*;

/** A patient of LHM (the case study calls patients "clients"). */
public class Client extends Person {
    private final Set<String> allergies = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

    public Client(String id, String name, String... allergies) {
        super(id, name);
        this.allergies.addAll(Arrays.asList(allergies));
    }

    public boolean isAllergicTo(String substance) { return allergies.contains(substance); }
    public Set<String> getAllergies() { return Collections.unmodifiableSet(allergies); }

    @Override public String getRole() { return "Client"; }
}
