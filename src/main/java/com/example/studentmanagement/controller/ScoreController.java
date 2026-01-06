package com.example.studentmanagement.controller;

import com.example.studentmanagement.entity.Score;
import com.example.studentmanagement.service.ScoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/score")
public class ScoreController {

    @Autowired
    private ScoreService scoreService;

    @Autowired
    private com.example.studentmanagement.repository.ScoreRepository scoreRepository; // Direct stats access

    @Autowired
    private com.example.studentmanagement.service.SubjectService subjectService;

    @Autowired
    private com.example.studentmanagement.service.StudentService studentService;

    @Autowired
    private com.example.studentmanagement.service.UserService userService;

    @GetMapping
    public String listScores(Model model, java.security.Principal principal,
            org.springframework.security.core.Authentication authentication,
            @RequestParam(defaultValue = "1") String year,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {

        boolean hasAccess = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_TEACHER"));

        if (hasAccess) {
            // Dashboard Stats
            long totalScores = scoreRepository.count();
            Double avgScore = scoreRepository.findAverageScore();
            if (avgScore == null)
                avgScore = 0.0;
            long passedCount = scoreRepository.countPassed();
            double passRate = (totalScores > 0) ? ((double) passedCount / totalScores) * 100 : 0;

            model.addAttribute("totalScores", totalScores);
            model.addAttribute("avgScore", String.format("%.1f", avgScore));
            model.addAttribute("passRate", String.format("%.1f%%", passRate));
        }

        java.util.List<com.example.studentmanagement.entity.Subject> subjects = subjectService.getSubjectsByYear(year);
        // Sort subjects by Semester then Name
        subjects.sort(java.util.Comparator.comparing(com.example.studentmanagement.entity.Subject::getSemester)
                .thenComparing(com.example.studentmanagement.entity.Subject::getName));

        java.util.List<com.example.studentmanagement.entity.Subject> sem1Subjects = subjects.stream()
                .filter(s -> s.getSemester().contains("1"))
                .collect(java.util.stream.Collectors.toList());

        java.util.List<com.example.studentmanagement.entity.Subject> sem2Subjects = subjects.stream()
                .filter(s -> s.getSemester().contains("2"))
                .collect(java.util.stream.Collectors.toList());

        java.util.List<com.example.studentmanagement.entity.Student> students;
        org.springframework.data.domain.Page<com.example.studentmanagement.entity.Student> studentPage = null;

        if (hasAccess) {
            org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page,
                    size);
            studentPage = studentService.getStudentsByYear(year, pageable);
            students = studentPage.getContent();
        } else {
            // User View Logic: Determine Student and wrap in List
            String username = principal.getName();

            // 1. Robust Student Lookup
            com.example.studentmanagement.entity.User user = userService.findByUsername(username);
            java.util.Optional<com.example.studentmanagement.entity.Student> studentOpt = java.util.Optional.empty();

            if (user != null) {
                studentOpt = studentService.getStudentByEmail(user.getEmail());
            }
            if (!studentOpt.isPresent()) { // Try directly as email/username
                studentOpt = studentService.getStudentByEmail(username);
            }
            if (!studentOpt.isPresent()) { // Try as ID
                studentOpt = studentService.getStudentByStudentId(username);
            }

            if (studentOpt.isPresent()) {
                students = java.util.Collections.singletonList(studentOpt.get());
            } else {
                students = java.util.Collections.emptyList();
            }
        }

        // Build the Matrix (Shared Logic)
        // Row: Student info + Map of Scores (Key: SubjectName, Value: Score)
        java.util.List<java.util.Map<String, Object>> scoreRows = new java.util.ArrayList<>();

        for (com.example.studentmanagement.entity.Student student : students) {
            java.util.Map<String, Object> row = new java.util.HashMap<>();
            row.put("student", student);

            // Fetch scores for this student
            java.util.List<Score> studentScores = scoreService.getScoresByStudentEmail(student.getEmail());

            java.util.Map<String, Object> subjectScores = new java.util.HashMap<>();
            java.util.List<Double> sem1Points = new java.util.ArrayList<>();
            java.util.List<Double> sem2Points = new java.util.ArrayList<>();

            for (Score s : studentScores) {
                // Match score to subject by Name.
                subjectScores.put(s.getSubject(), s);

                // Calculate GPA points
                double points = 0.0;
                if (s.getGradeLetter() != null) {
                    switch (s.getGradeLetter().toUpperCase()) {
                        case "A":
                            points = 4.0;
                            break;
                        case "B":
                            points = 3.0;
                            break;
                        case "C":
                            points = 2.0;
                            break;
                        case "D":
                            points = 1.0;
                            break;
                        case "E":
                            points = 0.5;
                            break; // Assuming E exists or F
                        case "F":
                            points = 0.0;
                            break;
                        default:
                            points = 0.0;
                    }
                } else if (s.getScore() != null) {
                    // Fallback if no grade letter calculation
                    if (s.getScore() >= 90)
                        points = 4.0;
                    else if (s.getScore() >= 80)
                        points = 3.0;
                    else if (s.getScore() >= 70)
                        points = 2.0;
                    else if (s.getScore() >= 60)
                        points = 1.0;
                    else
                        points = 0.0;
                }

                if (s.getSemester() != null
                        && (s.getSemester().contains("1") || s.getSemester().equalsIgnoreCase("Semester 1"))) {
                    sem1Points.add(points);
                } else if (s.getSemester() != null
                        && (s.getSemester().contains("2") || s.getSemester().equalsIgnoreCase("Semester 2"))) {
                    sem2Points.add(points);
                }
            }

            // Calculate Average GPA
            double gpaSem1 = sem1Points.isEmpty() ? 0.0
                    : sem1Points.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            double gpaSem2 = sem2Points.isEmpty() ? 0.0
                    : sem2Points.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

            row.put("scores", subjectScores);
            row.put("gpaSem1", String.format("%.2f", gpaSem1));
            row.put("gpaSem2", String.format("%.2f", gpaSem2));

            scoreRows.add(row);
        }

        model.addAttribute("subjects", subjects); // Keep for compatibility if needed
        model.addAttribute("sem1Subjects", sem1Subjects);
        model.addAttribute("sem2Subjects", sem2Subjects);
        model.addAttribute("scoreRows", scoreRows);
        model.addAttribute("selectedYear", year);

        // Add Pagination Attributes
        if (studentPage != null) {
            model.addAttribute("studentPage", studentPage);
            model.addAttribute("currentPage", page);
            model.addAttribute("totalPages", studentPage.getTotalPages());
            model.addAttribute("totalItems", studentPage.getTotalElements());
        }

        model.addAttribute("activePage", "score");
        return "score";
    }

    @GetMapping("/create")
    public String createScoreForm(Model model) {
        model.addAttribute("score", new Score());
        model.addAttribute("activePage", "score");
        return "create_score";
    }

    @PostMapping("/find-student")
    public String findStudentForScoring(@RequestParam("studentId") String studentId,
            @RequestParam("year") String year,
            Model model) {
        java.util.Optional<com.example.studentmanagement.entity.Student> studentOpt = studentService
                .getStudentByStudentId(studentId);

        if (studentOpt.isPresent()) {
            return "redirect:/score/student/" + studentOpt.get().getId() + "/grade?year=" + year;
        } else {
            model.addAttribute("error", "Student ID not found: " + studentId);
            model.addAttribute("score", new Score()); // Re-add empty score object if needed by template or just basic
                                                      // model
            model.addAttribute("activePage", "score");
            return "create_score";
        }
    }

    @GetMapping("/edit/{id}")
    public String editScoreForm(@PathVariable Long id, Model model) {
        Score score = scoreService.getScoreById(id);
        model.addAttribute("score", score);
        model.addAttribute("activePage", "score");
        return "edit_score";
    }

    @PostMapping("/edit/{id}")
    public String updateScore(@PathVariable Long id,
            @RequestParam("studentId") String studentId,
            @ModelAttribute Score score,
            Model model) {
        try {
            scoreService.updateScore(id, score, studentId);
            return "redirect:/score";
        } catch (Exception e) {
            model.addAttribute("error", "Error updating score: " + e.getMessage());
            model.addAttribute("score", scoreService.getScoreById(id));
            model.addAttribute("activePage", "score");
            return "edit_score";
        }
    }

    @GetMapping("/student/{id}/grade")
    public String gradeStudentForm(@PathVariable Long id,
            @RequestParam(defaultValue = "1") String year,
            @RequestParam(required = false) String semester, // New param
            Model model) {
        com.example.studentmanagement.entity.Student student = studentService.getStudentById(id);
        if (student == null) {
            return "redirect:/score";
        }

        java.util.List<com.example.studentmanagement.entity.Subject> subjects = subjectService.getSubjectsByYear(year);

        // Filter by semester if provided
        if (semester != null && !semester.isEmpty()) {
            final String semFilter = semester;
            subjects = subjects.stream()
                    .filter(s -> s.getSemester() != null
                            && (s.getSemester().contains(semFilter) || s.getSemester().equals(semFilter)))
                    .collect(java.util.stream.Collectors.toList());
        }

        // Sort (still good practice)
        subjects.sort(java.util.Comparator.comparing(com.example.studentmanagement.entity.Subject::getSemester)
                .thenComparing(com.example.studentmanagement.entity.Subject::getName));

        // Split for view
        java.util.List<com.example.studentmanagement.entity.Subject> sem1Subjects = subjects.stream()
                .filter(s -> s.getSemester() != null && (s.getSemester().contains("1") || s.getSemester().equals("1")))
                .collect(java.util.stream.Collectors.toList());

        java.util.List<com.example.studentmanagement.entity.Subject> sem2Subjects = subjects.stream()
                .filter(s -> s.getSemester() != null && (s.getSemester().contains("2") || s.getSemester().equals("2")))
                .collect(java.util.stream.Collectors.toList());

        java.util.List<Score> existingScores = scoreService.getScoresByStudentEmail(student.getEmail());

        // Map scores by subject name
        java.util.Map<String, Score> scoreMap = new java.util.HashMap<>();
        for (Score s : existingScores) {
            scoreMap.put(s.getSubject(), s);
        }

        model.addAttribute("student", student);
        // model.addAttribute("subjects", subjects); // No longer needed as single list
        model.addAttribute("sem1Subjects", sem1Subjects);
        model.addAttribute("sem2Subjects", sem2Subjects);
        model.addAttribute("scoreMap", scoreMap);
        model.addAttribute("year", year);
        model.addAttribute("activePage", "score");
        return "grade_student";
    }

    @PostMapping("/student/{id}/save-grades")
    public String saveStudentGrades(@PathVariable Long id,
            @RequestParam("year") String year,
            @RequestParam java.util.Map<String, String> allParams) {

        com.example.studentmanagement.entity.Student student = studentService.getStudentById(id);
        if (student == null) {
            return "redirect:/score";
        }

        // Iterate params to find "score_{subjectName}"
        for (java.util.Map.Entry<String, String> entry : allParams.entrySet()) {
            if (entry.getKey().startsWith("score_") && !entry.getValue().trim().isEmpty()) {
                String subjectName = entry.getKey().substring(6); // remove "score_"
                String scoreStr = entry.getValue();

                try {
                    Integer scoreVal = Integer.parseInt(scoreStr);
                    String semester = allParams.get("semester_" + subjectName);

                    // Call service to save/update
                    scoreService.saveOrUpdateScore(student, subjectName, scoreVal, semester);

                } catch (NumberFormatException e) {
                    // ignore
                }
            }
        }

        return "redirect:/score?year=" + year;
    }

    @RequestMapping(value = "/student/{id}/delete-all-scores", method = {
            org.springframework.web.bind.annotation.RequestMethod.GET,
            org.springframework.web.bind.annotation.RequestMethod.POST })
    public String deleteStudentScores(@PathVariable Long id, @RequestParam(defaultValue = "1") String year,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        try {
            // Fetch subjects for this year
            java.util.List<com.example.studentmanagement.entity.Subject> subjects = subjectService
                    .getSubjectsByYear(year);

            // Extract subject names
            java.util.List<String> subjectNames = subjects.stream()
                    .map(com.example.studentmanagement.entity.Subject::getName)
                    .collect(java.util.stream.Collectors.toList());

            // Delete scores
            scoreService.deleteScoresForStudentAndSubjects(id, subjectNames);
            redirectAttributes.addFlashAttribute("success", "Scores deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error deleting scores: " + e.getMessage());
        }

        return "redirect:/score?year=" + year;
    }
}
