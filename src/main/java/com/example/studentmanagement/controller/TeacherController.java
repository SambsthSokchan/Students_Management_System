package com.example.studentmanagement.controller;

import com.example.studentmanagement.entity.User;
import com.example.studentmanagement.repository.UserRepository;
import com.example.studentmanagement.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/teachers")
public class TeacherController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserService userService;

    @GetMapping
    public String listTeachers(Model model) {
        java.util.List<User> teachers = userRepository.findByRole("TEACHER");
        model.addAttribute("teachers", teachers);

        // Add Stats
        model.addAttribute("totalTeachers", teachers.size());
        model.addAttribute("totalSubjects", subjectRepository.count());
        model.addAttribute("totalStudents", studentRepository.count());

        model.addAttribute("activePage", "teachers");
        return "teacher_list";
    }

    @GetMapping("/create")
    public String createTeacherForm(Model model) {
        model.addAttribute("teacher", new User());
        model.addAttribute("activePage", "teachers");
        return "create_teacher";
    }

    @PostMapping("/create")
    public String createTeacher(@ModelAttribute User teacher, Model model) {
        try {
            teacher.setRole("TEACHER");
            userService.saveUser(teacher); // Handles password encoding
            return "redirect:/teachers?success=Teacher added successfully";
        } catch (Exception e) {
            model.addAttribute("error", "Error creating teacher: " + e.getMessage());
            model.addAttribute("teacher", teacher);
            model.addAttribute("activePage", "teachers");
            return "create_teacher";
        }
    }

    @GetMapping("/edit/{id}")
    public String editTeacherForm(@org.springframework.web.bind.annotation.PathVariable Long id, Model model) {
        if (id == null) {
            return "redirect:/teachers";
        }
        User teacher = userRepository.findById(id).orElse(null);
        if (teacher == null) {
            return "redirect:/teachers";
        }
        model.addAttribute("teacher", teacher);
        model.addAttribute("activePage", "teachers");
        return "edit_teacher";
    }

    @PostMapping("/edit/{id}")
    public String updateTeacher(@org.springframework.web.bind.annotation.PathVariable Long id,
            @ModelAttribute User teacher, Model model) {
        try {
            User existing = userRepository.findById(id).orElse(null);
            if (existing == null) {
                return "redirect:/teachers";
            }
            // Update fields
            existing.setUsername(teacher.getUsername());
            existing.setEmail(teacher.getEmail());

            // Update password only if provided
            if (teacher.getPassword() != null && !teacher.getPassword().isEmpty()) {
                // We need to encode it manually or use userService helper if available.
                // Since userService.saveUser encodes, we can't assume simple save is enough if
                // we set raw password on existing entity?
                // Actually userService.saveUser encodes whatever is in getPassword().
                // So if we set existing.setPassword(raw), saveUser will encode it.
                existing.setPassword(teacher.getPassword());
                userService.saveUser(existing);
            } else {
                // Just save without encoding (password already encoded in DB)
                // But wait, userService.saveUser ALWAYS encodes. We should avoid re-encoding.
                // We'll update repository directly if no password change
                userRepository.save(existing);
            }
            return "redirect:/teachers?success=Teacher updated successfully";
        } catch (Exception e) {
            model.addAttribute("error", "Error updating teacher: " + e.getMessage());
            model.addAttribute("teacher", teacher);
            model.addAttribute("activePage", "teachers");
            return "edit_teacher";
        }
    }

    @Autowired
    private com.example.studentmanagement.repository.SubjectRepository subjectRepository;

    @Autowired
    private com.example.studentmanagement.repository.StudentRepository studentRepository;

    @GetMapping("/detail/{id}")
    public String viewTeacherDetail(@org.springframework.web.bind.annotation.PathVariable Long id, Model model) {
        User teacher = userRepository.findById(id).orElse(null);
        if (teacher == null) {
            return "redirect:/teachers";
        }
        model.addAttribute("teacher", teacher);

        java.util.List<com.example.studentmanagement.entity.Subject> subjects = subjectRepository
                .findByTeacherNameOrderByYearAscSemesterAsc(teacher.getUsername());
        model.addAttribute("subjects", subjects);

        java.util.Map<Long, Integer> subjectStudentCounts = new java.util.HashMap<>();
        for (com.example.studentmanagement.entity.Subject sub : subjects) {
            // Normalize data for Student Match
            String sem = sub.getSemester().replace("Semester ", "");
            String year = sub.getYear();
            if (year.toLowerCase().startsWith("year")) {
                year = year.substring(5).trim();
            }

            java.util.List<com.example.studentmanagement.entity.Student> students = studentRepository
                    .findByYearAndSemester(year, sem);
            subjectStudentCounts.put(sub.getId(), students.size());
        }
        model.addAttribute("subjectStudentCounts", subjectStudentCounts);

        // Calculate Totals
        int totalStudentsTaught = subjectStudentCounts.values().stream().mapToInt(Integer::intValue).sum();
        int totalSubjects = subjects.size();

        model.addAttribute("totalStudentsTaught", totalStudentsTaught);
        model.addAttribute("totalSubjects", totalSubjects);

        model.addAttribute("activePage", "teachers");
        return "teacher_detail";
    }

    @GetMapping("/delete/{id}")
    public String deleteTeacher(@org.springframework.web.bind.annotation.PathVariable Long id) {
        userRepository.deleteById(id);
        return "redirect:/teachers?success=Teacher deleted successfully";
    }
}
