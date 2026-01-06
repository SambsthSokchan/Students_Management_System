package com.example.studentmanagement.repository;

import com.example.studentmanagement.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {
        Optional<Student> findByEmail(String email);

        Optional<Student> findByStudentId(String studentId);

        // Search method
        @Query("SELECT s FROM Student s WHERE " +
                        "LOWER(s.firstName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(s.lastName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(s.studentId) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
                        "LOWER(s.email) LIKE LOWER(CONCAT('%', :keyword, '%'))")
        org.springframework.data.domain.Page<Student> search(@Param("keyword") String keyword,
                        org.springframework.data.domain.Pageable pageable);

        List<Student> findByYear(String year);

        org.springframework.data.domain.Page<Student> findByYear(String year,
                        org.springframework.data.domain.Pageable pageable);

        List<Student> findByYearAndSemester(String year, String semester);

        org.springframework.data.domain.Page<Student> findByYearAndSemester(String year, String semester,
                        org.springframework.data.domain.Pageable pageable);

        long countByGender(String gender);
}
