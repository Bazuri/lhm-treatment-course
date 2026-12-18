package lhm.model;

/** Abstract base for every person known to LHM. Holds the shared identity data. */
public abstract class Person {
    private final String id;
    private final String name;

    protected Person(String id, String name) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("id is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("name is required");
        this.id = id;
        this.name = name;
    }

    public String getId() { return id; }
    public String getName() { return name; }

    /** Each subclass describes its own role (polymorphism). */
    public abstract String getRole();
}
