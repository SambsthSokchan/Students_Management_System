package com.example.studentmanagement.repository;

import com.example.studentmanagement.entity.Subject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {
    Subject findByName(String name);

    // Support pagination
    Page<Subject> findByYear(String year, Pageable pageable);

    // Keep list version if needed elsewhere, otherwise maybe remove it?
    // Service uses list version for non-paginated access?
    // Actually strict requirement says "Restore", let's keep both to be safe or
    // just pageable.
    // But existing calls elsewhere might expect List.
    List<Subject> findByYear(String year);

    int countByYearAndSemester(String year, String semester);

    Page<Subject> findByYearAndSemester(String year, String semester, Pageable pageable);

    List<Subject> findByTeacherNameOrderByYearAscSemesterAsc(String teacherName);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(DISTINCT s.teacherName) FROM Subject s")
    long countDistinctTeacherNames();
}
