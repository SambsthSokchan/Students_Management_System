package com.example.studentmanagement.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {

    @Autowired
    private com.example.studentmanagement.repository.StudentRepository studentRepository;

    @Autowired
    private com.example.studentmanagement.repository.UserRepository userRepository;

    @Autowired
    private com.example.studentmanagement.repository.SubjectRepository subjectRepository;

    @Autowired
    private com.example.studentmanagement.repository.ScoreRepository scoreRepository;

    @Autowired
    private com.example.studentmanagement.repository.AttendanceRepository attendanceRepository;

    @GetMapping("/")
    public String index() {
        return "redirect:/login";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        // Admin Dashboard Stats
        long totalStudents = studentRepository.count();
        long totalAdmins = userRepository.countByRole("ADMIN");
        long totalTeachers = userRepository.countByRole("TEACHER");
        long totalSubjects = subjectRepository.count();
        long totalScores = scoreRepository.count();

        long totalAttendance = attendanceRepository.count();
        long presentAttendance = attendanceRepository.countByStatusIgnoreCase("PRESENT");
        double attendanceRate = (totalAttendance > 0) ? ((double) presentAttendance / totalAttendance) * 100 : 0.0;

        model.addAttribute("totalStudents", totalStudents);
        model.addAttribute("totalAdmins", totalAdmins);
        model.addAttribute("totalTeachers", totalTeachers);
        model.addAttribute("totalSubjects", totalSubjects);
        model.addAttribute("totalScores", totalScores);
        model.addAttribute("attendanceRate", String.format("%.1f%%", attendanceRate));

        model.addAttribute("activePage", "dashboard");
        return "dashboard";
    }
}
