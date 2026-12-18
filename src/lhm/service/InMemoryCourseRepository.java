package lhm.service;

import java.util.*;
import lhm.model.TreatmentCourse;

/** Simple map-backed repository, suitable for the prototype and for tests. */
public class InMemoryCourseRepository implements CourseRepository {
    private final Map<String, TreatmentCourse> store = new LinkedHashMap<>();

    @Override public void save(TreatmentCourse c) { store.put(c.getId(), c); }
    @Override public Optional<TreatmentCourse> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }
    @Override public List<TreatmentCourse> findAll() { return List.copyOf(store.values()); }
}
