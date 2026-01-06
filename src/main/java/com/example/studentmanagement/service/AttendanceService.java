package com.example.studentmanagement.service;

import com.example.studentmanagement.entity.Attendance;
import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.repository.AttendanceRepository;
import com.example.studentmanagement.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class AttendanceService {

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private StudentRepository studentRepository;

    public List<Attendance> getAllAttendance() {
        return attendanceRepository.findAll();
    }

    public List<Attendance> getAttendanceByStudentEmail(String email) {
        return attendanceRepository.findByStudent_Email(email);
    }

    public List<Attendance> searchAttendance(String keyword) {
        return attendanceRepository.findBySubjectContainingIgnoreCase(keyword);
    }

    public List<Attendance> searchAttendanceForStudent(String email, String keyword) {
        return attendanceRepository.findByStudent_EmailAndSubjectContainingIgnoreCase(email, keyword);
    }

    public void saveAttendance(Attendance attendance) {
        // Prevent duplicate for same student and date
        Optional<Attendance> existing = attendanceRepository.findByStudentAndDate(attendance.getStudent(),
                attendance.getDate());
        if (existing.isPresent()) {
            throw new RuntimeException("Attendance already exists for this student on this date.");
        }
        attendanceRepository.save(attendance);
    }

    public void createAttendanceForStudentId(String studentId, LocalDate date, String status, String subject) {
        Student student = studentRepository.findByStudentId(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));

        if (subject == null || subject.trim().isEmpty()) {
            subject = "General";
        }

        Attendance attendance = new Attendance(student, date, status, subject);
        saveAttendance(attendance);
    }

    public void createAttendanceForStudentName(String firstName, LocalDate date, String status) {
        // ... existing code ...
        throw new UnsupportedOperationException("Search by name not fully implemented yet");
    }

    @SuppressWarnings("null")
    public Attendance getAttendanceById(Long id) {
        return attendanceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Attendance not found with ID: " + id));
    }

    public void updateAttendance(Long id, LocalDate date, String studentId, String status, String subject) {
        Attendance attendance = getAttendanceById(id);

        // Update fields
        attendance.setDate(date);
        attendance.setStatus(status);
        if (subject != null && !subject.trim().isEmpty()) {
            attendance.setSubject(subject);
        }

        // If student ID changed, fetch new student
        if (!attendance.getStudent().getStudentId().equals(studentId)) {
            Student student = studentRepository.findByStudentId(studentId)
                    .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));
            attendance.setStudent(student);
        }

        // Check for duplicates (excluding self)
        Optional<Attendance> existing = attendanceRepository.findByStudentAndDate(attendance.getStudent(), date);
        if (existing.isPresent() && !existing.get().getId().equals(id)) {
            throw new RuntimeException("Attendance already exists for this student on this date.");
        }

        attendanceRepository.save(attendance);
        attendanceRepository.save(attendance);
    }

    public List<Attendance> getAttendanceBySubject(String subjectName) {
        return attendanceRepository.findBySubjectOrderByDateDesc(subjectName);
    }

    public org.springframework.data.domain.Page<Attendance> getAttendanceBySubjectPaginated(String subjectName,
            int page, int size) {
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);
        return attendanceRepository.findBySubjectOrderByDateDesc(subjectName, pageable);
    }

    public void saveOrUpdateAttendance(Student student, LocalDate date, String status, String subject, String note) {
        Optional<Attendance> existing = attendanceRepository.findByStudentAndDateAndSubject(student, date, subject);
        Attendance attendance;
        if (existing.isPresent()) {
            attendance = existing.get();
            attendance.setStatus(status);
            attendance.setNote(note);
        } else {
            attendance = new Attendance(student, date, status, subject, note);
        }
        attendanceRepository.save(attendance);
    }

    public void deleteAttendance(Long id) {
        attendanceRepository.deleteById(id);
    }

    @org.springframework.transaction.annotation.Transactional
    public void deleteAttendanceByStudent(Student student) {
        attendanceRepository.deleteByStudent(student);
    }

    @org.springframework.transaction.annotation.Transactional
    public void deleteAttendanceBySubjectName(String subjectName) {
        attendanceRepository.deleteBySubject(subjectName);
    }
}
