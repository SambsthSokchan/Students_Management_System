package com.example.studentmanagement.controller;

import com.example.studentmanagement.entity.Subject;
import com.example.studentmanagement.service.SubjectService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@Controller
@RequestMapping("/subjects")
public class SubjectController {

    @Autowired
    private SubjectService subjectService;

    @Autowired
    private com.example.studentmanagement.repository.SubjectRepository subjectRepository; // Direct access for stats

    @Autowired
    private com.example.studentmanagement.repository.UserRepository userRepository;

    @GetMapping
    public String listSubjects(Model model,
            @RequestParam(defaultValue = "1") String year,
            @RequestParam(defaultValue = "1") String semester,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<Subject> subjectPage;

        // Dashboard Stats
        long totalSubjects = subjectRepository.count();
        long totalTeachers = subjectRepository.countDistinctTeacherNames();
        model.addAttribute("totalSubjects", totalSubjects);
        model.addAttribute("totalTeachers", totalTeachers);

        // Normalize semester input
        String searchSemester = semester;
        if ("1".equals(semester))
            searchSemester = "Semester 1";
        if ("2".equals(semester))
            searchSemester = "Semester 2";

        // Always filter by semester now (Default is Semester 1)
        if (searchSemester == null || searchSemester.isEmpty()) {
            searchSemester = "Semester 1";
            semester = "1";
        }

        subjectPage = subjectService.getSubjectsByYearAndSemester(year, searchSemester, pageable);
        model.addAttribute("selectedSemester", semester);

        model.addAttribute("subjects", subjectPage);
        model.addAttribute("selectedYear", year);
        model.addAttribute("activePage", "subjects_list");
        return "subjects";
    }

    @GetMapping("/create")
    public String createSubjectForm(Model model) {
        model.addAttribute("subject", new Subject());
        model.addAttribute("teachers", userRepository.findByRole("TEACHER"));
        model.addAttribute("activePage", "subjects_list");
        return "create_subject";
    }

    @PostMapping("/create")
    public String saveSubject(@ModelAttribute Subject subject, Model model) {
        try {
            if (subject.getCode() == null || subject.getCode().trim().isEmpty()) {
                subject.setCode("SUB-" + System.currentTimeMillis());
            }
            subjectService.saveSubject(subject);
            model.addAttribute("success", true);
            model.addAttribute("subject", new Subject()); // Reset form
            model.addAttribute("teachers", userRepository.findByRole("TEACHER")); // Re-populate
            model.addAttribute("activePage", "subjects_list");
            return "create_subject";
        } catch (Exception e) {
            model.addAttribute("error", "Error saving subject (Code or Name might be duplicate).");
            model.addAttribute("subject", subject);
            model.addAttribute("teachers", userRepository.findByRole("TEACHER")); // Re-populate
            model.addAttribute("activePage", "subjects_list");
            return "create_subject";
        }
    }

    @GetMapping("/edit/{id}")
    public String editSubjectForm(@PathVariable Long id, Model model) {
        Subject subject = subjectService.getSubjectById(id);
        if (subject == null) {
            return "redirect:/subjects";
        }
        model.addAttribute("subject", subject);
        model.addAttribute("teachers", userRepository.findByRole("TEACHER"));
        model.addAttribute("activePage", "subjects_list");
        return "edit_subject";
    }

    @PostMapping("/edit/{id}")
    public String updateSubject(@PathVariable Long id, @ModelAttribute Subject subject, Model model) {
        try {
            Subject existing = subjectService.getSubjectById(id);
            existing.setName(subject.getName());
            existing.setCode(subject.getCode());
            existing.setTeacherName(subject.getTeacherName());
            existing.setYear(subject.getYear());
            existing.setSemester(subject.getSemester());
            subjectService.saveSubject(existing);

            String semParam = "1";
            if (subject.getSemester() != null && subject.getSemester().contains("2"))
                semParam = "2";

            return "redirect:/subjects?year=" + subject.getYear() + "&semester=" + semParam;
        } catch (Exception e) {
            model.addAttribute("error", "Error updating subject.");
            model.addAttribute("subject", subject);
            return "edit_subject";
        }
    }

    @RequestMapping(value = "/delete/{id}", method = { org.springframework.web.bind.annotation.RequestMethod.GET,
            org.springframework.web.bind.annotation.RequestMethod.POST })
    public String deleteSubject(@PathVariable Long id,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        String year = "1";
        String semester = "1";
        try {
            Subject subject = subjectService.getSubjectById(id);
            if (subject != null) {
                year = subject.getYear();
                if (subject.getSemester() != null && subject.getSemester().contains("2"))
                    semester = "2";
            }

            subjectService.deleteSubject(id);
            redirectAttributes.addFlashAttribute("success", "Subject deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error deleting subject. It may be used in other records.");
        }
        return "redirect:/subjects?year=" + year + "&semester=" + semester;
    }
}
