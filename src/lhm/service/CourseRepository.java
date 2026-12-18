package lhm.service;

import java.util.List;
import java.util.Optional;
import lhm.model.TreatmentCourse;

/** Persistence component interface. A database version can replace the in-memory one. */
public interface CourseRepository {
    void save(TreatmentCourse course);
    Optional<TreatmentCourse> findById(String id);
    List<TreatmentCourse> findAll();
}
