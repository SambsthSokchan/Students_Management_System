package com.example.studentmanagement.repository;

import com.example.studentmanagement.entity.Attendance;
import com.example.studentmanagement.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByDate(LocalDate date);

    Optional<Attendance> findByStudentAndDate(Student student, LocalDate date);

    Optional<Attendance> findByStudentAndDateAndSubject(Student student, LocalDate date, String subject);

    List<Attendance> findByStudent_Email(String email);

    // Search methods
    List<Attendance> findBySubjectContainingIgnoreCase(String keyword);

    List<Attendance> findByStudent_EmailAndSubjectContainingIgnoreCase(String email, String keyword);

    List<Attendance> findBySubjectOrderByDateDesc(String subject);

    org.springframework.data.domain.Page<Attendance> findBySubjectOrderByDateDesc(String subject,
            org.springframework.data.domain.Pageable pageable);

    void deleteByStudent(Student student);

    void deleteBySubject(String subject);

    long countByStatusIgnoreCase(String status);
}
