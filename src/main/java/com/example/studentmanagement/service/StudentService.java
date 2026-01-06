package com.example.studentmanagement.service;

import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

@Service
@SuppressWarnings("null")
public class StudentService {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private com.example.studentmanagement.repository.SubjectRepository subjectRepository;

    @Autowired
    private com.example.studentmanagement.service.ScoreService scoreService;

    @Autowired
    private com.example.studentmanagement.service.AttendanceService attendanceService;

    @Autowired
    private com.example.studentmanagement.repository.UserRepository userRepository;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    public Page<Student> getAllStudents(
            Pageable pageable) {
        return studentRepository.findAll(pageable);
    }

    public void saveStudent(Student student) {
        syncSubjectWithDepartment(student.getDepartment());
        studentRepository.save(student);
        createOrUpdateUser(student);
    }

    public void updateStudent(Student updatedStudent) {
        Student existingStudent = studentRepository.findById(updatedStudent.getId())
                .orElseThrow(() -> new RuntimeException("Student not found"));

        syncSubjectWithDepartment(updatedStudent.getDepartment());

        existingStudent.setFirstName(updatedStudent.getFirstName());
        existingStudent.setLastName(updatedStudent.getLastName());
        existingStudent.setEmail(updatedStudent.getEmail());
        existingStudent.setStudentId(updatedStudent.getStudentId());
        existingStudent.setGrade(updatedStudent.getGrade());
        existingStudent.setGender(updatedStudent.getGender());
        existingStudent.setBirthDate(updatedStudent.getBirthDate());
        existingStudent.setDepartment(updatedStudent.getDepartment());
        existingStudent.setEnrollmentDate(updatedStudent.getEnrollmentDate());
        existingStudent.setStatus(updatedStudent.getStatus());
        existingStudent.setYear(updatedStudent.getYear());
        existingStudent.setSemester(updatedStudent.getSemester());

        studentRepository.save(existingStudent);
        createOrUpdateUser(existingStudent);
    }

    private void createOrUpdateUser(Student student) {
        if (student.getEmail() == null || student.getEmail().isEmpty())
            return;

        com.example.studentmanagement.entity.User user = userRepository.findByEmail(student.getEmail()).orElse(null);
        if (user == null) {
            user = new com.example.studentmanagement.entity.User();
            user.setEmail(student.getEmail());
            user.setUsername(student.getStudentId()); // Use Student ID as username
            user.setPassword(passwordEncoder.encode("password")); // Default password
            user.setRole("USER");
            userRepository.save(user);
        } else {
            // Ensure username matches ID if possible, or just keep existing
            if (!user.getUsername().equals(student.getStudentId())) {
                // user.setUsername(student.getStudentId()); // Optional: force sync username
            }
        }
    }

    private void syncSubjectWithDepartment(String department) {
        if (department != null && !department.isEmpty() && subjectRepository.findByName(department) == null) {
            com.example.studentmanagement.entity.Subject newSubject = new com.example.studentmanagement.entity.Subject();
            newSubject.setName(department);
            newSubject.setCode("SUB-" + department.toUpperCase().substring(0, Math.min(3, department.length())) + "-"
                    + (int) (Math.random() * 1000));
            subjectRepository.save(newSubject);
        }
    }

    public Student getStudentById(Long id) {
        return studentRepository.findById(id).orElse(null);
    }

    public Optional<Student> getStudentByStudentId(String studentId) {
        return studentRepository.findByStudentId(studentId);
    }

    public Optional<Student> getStudentByEmail(String email) {
        return studentRepository.findByEmail(email);
    }

    public void deleteStudent(Long id) {
        Student student = studentRepository.findById(id).orElseThrow(() -> new RuntimeException("Student not found"));
        // Cascade delete scores
        scoreService.deleteScoresByStudent(student);
        // Cascade delete attendance
        attendanceService.deleteAttendanceByStudent(student);
        studentRepository.deleteById(id);
    }

    public Page<Student> searchStudents(String keyword,
            Pageable pageable) {
        return studentRepository.search(keyword, pageable);
    }

    public List<Student> getStudentsByYear(String year) {
        return studentRepository.findByYear(year);
    }

    public Page<Student> getStudentsByYear(String year, Pageable pageable) {
        return studentRepository.findByYear(year, pageable);
    }

    public Page<Student> getStudentsByYearAndSemester(String year, String semester, Pageable pageable) {
        return studentRepository.findByYearAndSemester(year, semester, pageable);
    }
}
