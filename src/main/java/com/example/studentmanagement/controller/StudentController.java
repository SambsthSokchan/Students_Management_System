package com.example.studentmanagement.controller;

import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@Controller
@RequestMapping("/students")
public class StudentController {

    @Autowired
    private StudentService studentService;

    @Autowired
    private com.example.studentmanagement.service.UserService userService;

    @Autowired
    private com.example.studentmanagement.repository.StudentRepository studentRepository;

    @Autowired
    private com.example.studentmanagement.repository.SubjectRepository subjectRepository;

    @GetMapping
    public String listStudents(Model model, java.security.Principal principal,
            org.springframework.security.core.Authentication authentication,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "year", required = false) String year,
            @RequestParam(value = "semester", required = false) String semester,
            @RequestParam(value = "subjectId", required = false) Long subjectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_TEACHER"));

        if (year != null)
            model.addAttribute("year", year);
        if (semester != null)
            model.addAttribute("semester", semester);

        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);
        org.springframework.data.domain.Page<Student> studentPage;

        if (isAdmin) {
            // Dashboard Stats for Admin/Teacher
            long totalStudents = studentRepository.count();
            long maleStudents = studentRepository.countByGender("Male");
            long femaleStudents = studentRepository.countByGender("Female");
            model.addAttribute("totalStudents", totalStudents);
            model.addAttribute("maleStudents", maleStudents);
            model.addAttribute("femaleStudents", femaleStudents);

            if (keyword != null && !keyword.trim().isEmpty()) {
                studentPage = studentService.searchStudents(keyword, pageable);
                model.addAttribute("activePage", "students_list");
                model.addAttribute("pageTitle", "Search Results");
            } else if (subjectId != null) {
                // Filter by Subject Context
                com.example.studentmanagement.entity.Subject subject = subjectRepository.findById(subjectId)
                        .orElse(null);
                if (subject != null) {
                    // Filter students by Subject's Year and Semester
                    String searchYear = subject.getYear();
                    if (searchYear.toLowerCase().startsWith("year")) {
                        searchYear = searchYear.substring(4).trim(); // "Year 1" -> "1"
                    }

                    String searchSemester = subject.getSemester();
                    if (searchSemester != null && searchSemester.toLowerCase().startsWith("semester")) {
                        searchSemester = searchSemester.replace("Semester", "").trim(); // "Semester 1" -> "1"
                    }

                    studentPage = studentService.getStudentsByYearAndSemester(searchYear, searchSemester,
                            pageable);

                    model.addAttribute("subject", subject);
                    model.addAttribute("studentCount", studentPage.getTotalElements());
                    model.addAttribute("activePage", "subjects_list"); // Highlight Subjects menu
                    model.addAttribute("pageTitle", null); // Clear title to let template use Subject Header
                } else {
                    // Fallback if ID invalid
                    studentPage = studentService.getAllStudents(pageable);
                    model.addAttribute("activePage", "students_list");
                }
            } else if (year != null && semester != null) {
                // Normalize year for query: "1" -> "Year 1" if DB stores "Year 1"
                String searchYear = year;
                if (!year.toLowerCase().startsWith("year")) {
                    searchYear = "Year " + year;
                }
                studentPage = studentService.getStudentsByYearAndSemester(searchYear, semester, pageable);
                model.addAttribute("activePage", "students_list");
                model.addAttribute("pageTitle", "Students in " + searchYear + " - " + semester);
            } else {
                studentPage = studentService.getAllStudents(pageable);
                model.addAttribute("activePage", "students_list"); // Highlight Students menu
                model.addAttribute("pageTitle", "All Student List");
            }
        } else {
            // User role: show only their own info
            String username = principal.getName();
            com.example.studentmanagement.entity.User user = userService.findByUsername(username);

            if (user != null) {
                java.util.Optional<Student> student = studentService.getStudentByEmail(user.getEmail());
                if (student.isPresent()) {
                    List<Student> singleList = java.util.Collections.singletonList(student.get());
                    studentPage = new org.springframework.data.domain.PageImpl<>(singleList);

                    // Calculate subject count for student's current year and semester
                    String studentYear = student.get().getYear(); // Should be "1", "2" etc. matching Subject entity
                    if (studentYear != null && studentYear.startsWith("Year")) {
                        // If it happens to be "Year 1", strip "Year " -> "1"
                        studentYear = studentYear.replace("Year", "").trim();
                    }

                    String semesterVal = student.get().getSemester();
                    String studentSemester = "Semester 1"; // Default
                    if (semesterVal != null) {
                        if (semesterVal.contains("1") || semesterVal.equalsIgnoreCase("Semester 1")) {
                            studentSemester = "Semester 1";
                        } else if (semesterVal.contains("2") || semesterVal.equalsIgnoreCase("Semester 2")) {
                            studentSemester = "Semester 2";
                        }
                    }

                    int subjectCount = subjectRepository.countByYearAndSemester(studentYear, studentSemester);
                    model.addAttribute("subjectCount", subjectCount);

                } else {
                    studentPage = org.springframework.data.domain.Page.empty();
                }
            } else {
                studentPage = org.springframework.data.domain.Page.empty();
            }
        }

        model.addAttribute("students", studentPage);
        model.addAttribute("keyword", keyword);
        // model.addAttribute("activePage", "students_list"); // Moved to logic blocks
        return "students";
    }

    @GetMapping("/create")
    public String createStudentForm(Model model) {
        model.addAttribute("student", new Student());
        model.addAttribute("subjects", subjectRepository.findAll());
        model.addAttribute("activePage", "students_list");
        return "create_student";
    }

    @PostMapping("/create")
    public String createStudent(@ModelAttribute Student student, Model model) {
        try {
            studentService.saveStudent(student);
            // Return to the form but with a success flag
            // Re-initialize student to empty for "Add new student" button
            model.addAttribute("success", true);
            model.addAttribute("student", new Student());
            model.addAttribute("subjects", subjectRepository.findAll()); // Reload subjects
            model.addAttribute("activePage", "students_list");
            return "create_student";
        } catch (Exception e) {
            String errorMessage = "Error saving student.";
            if (e.getMessage().contains("students_email_key") || e.getMessage().contains("Duplicate")) {
                errorMessage = "A student with this email address already exists.";
            } else {
                errorMessage += " " + e.getMessage();
            }
            model.addAttribute("error", errorMessage);
            model.addAttribute("subjects", subjectRepository.findAll()); // Reload subjects
            model.addAttribute("activePage", "students_list");
            return "create_student";
        }
    }

    @GetMapping("/edit/{id}")
    public String editStudentForm(@PathVariable Long id, Model model) {
        model.addAttribute("student", studentService.getStudentById(id));
        model.addAttribute("subjects", subjectRepository.findAll());
        model.addAttribute("activePage", "students_list");
        return "edit_student";
    }

    @PostMapping("/{id}")
    public String updateStudent(@PathVariable Long id, @ModelAttribute Student student, Model model) {
        try {
            student.setId(id); // Ensure ID is set
            studentService.updateStudent(student);
            return "redirect:/students";
        } catch (Exception e) {
            String errorMessage = "Error updating student.";
            if (e.getMessage().contains("students_email_key") || e.getMessage().contains("Duplicate")) {
                errorMessage = "Email or Student ID already exists.";
            } else {
                errorMessage += " " + e.getMessage();
            }
            model.addAttribute("error", errorMessage);
            model.addAttribute("student", student); // Pass back the form data
            model.addAttribute("activePage", "students_list");
            return "edit_student";
        }
    }

    @GetMapping("/detail/{id}")
    public String viewStudentDetail(@PathVariable Long id, Model model) {
        Student student = studentService.getStudentById(id);
        if (student == null) {
            return "redirect:/students";
        }
        model.addAttribute("student", student);

        // Calculate GPA
        double totalPoints = 0;
        int scoreCount = 0;
        if (student.getScores() != null && !student.getScores().isEmpty()) {
            for (com.example.studentmanagement.entity.Score s : student.getScores()) {
                String g = s.getGradeLetter();
                if (g == null)
                    continue;
                switch (g.toUpperCase()) {
                    case "A":
                        totalPoints += 4.0;
                        break;
                    case "B":
                        totalPoints += 3.0;
                        break;
                    case "C":
                        totalPoints += 2.0;
                        break;
                    case "D":
                        totalPoints += 1.0;
                        break;
                    case "F":
                        totalPoints += 0.0;
                        break;
                    default:
                        break; // Ignore unknowns
                }
                scoreCount++;
            }
        }
        String gpa = scoreCount > 0 ? String.format("%.2f", totalPoints / scoreCount) : "N/A";
        model.addAttribute("gpa", gpa);

        // Calculate Attendance
        int presentCount = 0;
        int totalAtt = 0;
        if (student.getAttendances() != null && !student.getAttendances().isEmpty()) {
            totalAtt = student.getAttendances().size();
            for (com.example.studentmanagement.entity.Attendance a : student.getAttendances()) {
                if ("Present".equalsIgnoreCase(a.getStatus())) {
                    presentCount++;
                }
            }
        }
        String attendanceRate = totalAtt > 0 ? String.format("%.0f%%", (double) presentCount / totalAtt * 100) : "N/A";
        model.addAttribute("attendanceRate", attendanceRate);

        model.addAttribute("activePage", "students_list");
        return "student_detail";
    }

    @RequestMapping(value = "/delete/{id}", method = { org.springframework.web.bind.annotation.RequestMethod.GET,
            org.springframework.web.bind.annotation.RequestMethod.POST })
    public String deleteStudent(@PathVariable Long id,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        try {
            studentService.deleteStudent(id);
            redirectAttributes.addFlashAttribute("success", "Student deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Cannot delete student. They may have associated records that cannot be removed.");
            e.printStackTrace(); // Log the error for debugging
        }
        return "redirect:/students";
    }
}
