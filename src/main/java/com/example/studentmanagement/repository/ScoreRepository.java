package com.example.studentmanagement.repository;

import com.example.studentmanagement.entity.Score;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScoreRepository extends JpaRepository<Score, Long> {
    List<Score> findByStudent_StudentId(String studentId);

    List<Score> findByStudent_Email(String email);

    java.util.Optional<Score> findByStudentAndSubject(com.example.studentmanagement.entity.Student student,
            String subject);

    // Search methods
    List<Score> findBySubjectContainingIgnoreCase(String keyword);

    List<Score> findByStudent_EmailAndSubjectContainingIgnoreCase(String email, String keyword);

    // Delete methods for Cascading Delete
    void deleteByStudent(com.example.studentmanagement.entity.Student student);

    void deleteBySubject(String subject);

    @org.springframework.data.jpa.repository.Query("SELECT AVG(s.score) FROM Score s")
    Double findAverageScore();

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(s) FROM Score s WHERE s.score >= 50")
    long countPassed();
}
