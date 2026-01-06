package com.example.studentmanagement.controller;

import com.example.studentmanagement.entity.Attendance;
import com.example.studentmanagement.service.AttendanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Controller
@RequestMapping("/attendance")
public class AttendanceController {

    @Autowired
    private AttendanceService attendanceService;

    @Autowired
    private com.example.studentmanagement.repository.AttendanceRepository attendanceRepository; // Direct stats access

    @Autowired
    private com.example.studentmanagement.service.SubjectService subjectService;

    @Autowired
    private com.example.studentmanagement.service.UserService userService;

    @GetMapping
    public String listAttendance(Model model,
            @RequestParam(required = false) String year,
            @RequestParam(required = false) String semester,
            java.security.Principal principal) {

        // Check if semester was explicitly provided before overriding default
        boolean semesterProvided = (semester != null);

        // Default values if not provided
        if (year == null)
            year = "1";
        if (semester == null)
            semester = "1";

        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();

        boolean isAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_TEACHER"));

        if (isAdmin) {
            // Dashboard Stats
            long totalRecords = attendanceRepository.count();
            long presentCount = attendanceRepository.countByStatusIgnoreCase("PRESENT");
            double presenceRate = (totalRecords > 0) ? ((double) presentCount / totalRecords) * 100 : 0;

            model.addAttribute("totalRecords", totalRecords);
            model.addAttribute("presentRate", String.format("%.1f%%", presenceRate));
            model.addAttribute("issueCount", totalRecords - presentCount);
        }

        if (!isAdmin && principal != null) {
            String username = principal.getName();

            // Try lookup via User entity first (safer if username != email)
            // This mirrors StudentController logic
            com.example.studentmanagement.entity.User user = userService.findByUsername(username);
            java.util.Optional<com.example.studentmanagement.entity.Student> studentOpt = java.util.Optional.empty();

            if (user != null) {
                studentOpt = studentService.getStudentByEmail(user.getEmail());
            }

            // Fallback: Try username as Email or Student ID directly
            if (!studentOpt.isPresent()) {
                studentOpt = studentService.getStudentByEmail(username);
            }
            if (!studentOpt.isPresent()) {
                studentOpt = studentService.getStudentByStudentId(username);
            }

            if (studentOpt.isPresent()) {
                // Force year for students
                year = studentOpt.get().getYear();

                // If semester wasn't provided, use student's current semester
                if (!semesterProvided && studentOpt.get().getSemester() != null) {
                    semester = studentOpt.get().getSemester();
                    if (semester.toLowerCase().contains("semester")) {
                        semester = semester.replace("Semester", "").trim();
                    }
                }
            }
        }

        // Filter subjects by semester
        // We fetch all by year first
        java.util.List<com.example.studentmanagement.entity.Subject> subjects = subjectService.getSubjectsByYear(year);
        // Then filter list
        final String sem = semester;
        subjects = subjects.stream().filter(s -> {
            if ("1".equals(sem))
                return "Semester 1".equalsIgnoreCase(s.getSemester()) || "1".equals(s.getSemester());
            if ("2".equals(sem))
                return "Semester 2".equalsIgnoreCase(s.getSemester()) || "2".equals(s.getSemester());
            return true;
        }).collect(java.util.stream.Collectors.toList());

        model.addAttribute("subjects", subjects);
        model.addAttribute("selectedYear", year);
        model.addAttribute("selectedSemester", semester);
        model.addAttribute("isAdmin", isAdmin); // Pass
                                                // for
                                                // UI
                                                // hiding
        model.addAttribute("activePage", "attendance");
        return "attendance";
    }

    @GetMapping("/create")
    public String createAttendanceForm(Model model) {
        model.addAttribute("subjects", subjectService.getAllSubjects());
        model.addAttribute("activePage", "attendance");
        return "create_attendance";
    }

    @PostMapping("/create")
    public String createAttendance(@RequestParam("studentId") String studentId,
            @RequestParam(value = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(value = "subject", required = false) String subject,
            Model model) {
        if (date == null) {
            date = LocalDate.now();
        }
        try {
            attendanceService.createAttendanceForStudentId(studentId, date, "PRESENT", subject);
            model.addAttribute("success", true);
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
        }
        model.addAttribute("activePage", "attendance");
        return "create_attendance";
    }

    @GetMapping("/edit/{id}")
    public String editAttendanceForm(@PathVariable Long id, Model model) {
        Attendance attendance = attendanceService.getAttendanceById(id);
        model.addAttribute("attendance", attendance);
        model.addAttribute("activePage", "attendance");
        return "edit_attendance";
    }

    @PostMapping("/edit/{id}")
    public String updateAttendance(@PathVariable Long id,
            @RequestParam("studentId") String studentId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(value = "subject", required = false) String subject,
            Model model) {
        try {
            attendanceService.updateAttendance(id, date, studentId, "PRESENT", subject); // Default status for now
            return "redirect:/attendance";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("attendance", attendanceService.getAttendanceById(id));
            model.addAttribute("activePage", "attendance");
            return "edit_attendance";
        }
    }

    @Autowired
    private com.example.studentmanagement.service.StudentService studentService;

    @GetMapping("/subject/{id}")
    public String getSubjectAttendanceHistory(@PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestHeader(value = "X-Requested-With", required = false) String requestedWith,
            Model model,
            java.security.Principal principal) {

        com.example.studentmanagement.entity.Subject subject = subjectService.getSubjectById(id);
        if (subject == null) {
            return "redirect:/attendance";
        }

        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication();

        boolean isAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_TEACHER"));

        java.util.List<Attendance> history;
        int totalItems;
        int totalPages;

        if (!isAdmin && principal != null) {
            // Student View: Fetch ALL, Filter, then Manual Pagination
            // This is necessary because we filter by student ID in Java
            java.util.List<Attendance> fullHistory = attendanceService.getAttendanceBySubject(subject.getName());
            String username = principal.getName();
            com.example.studentmanagement.entity.User user = userService.findByUsername(username);
            java.util.Optional<com.example.studentmanagement.entity.Student> studentOpt = java.util.Optional.empty();

            if (user != null) {
                studentOpt = studentService.getStudentByEmail(user.getEmail());
            }
            if (!studentOpt.isPresent()) {
                studentOpt = studentService.getStudentByEmail(username);
            }
            if (!studentOpt.isPresent()) {
                studentOpt = studentService.getStudentByStudentId(username);
            }

            if (studentOpt.isPresent()) {
                Long studentId = studentOpt.get().getId();
                fullHistory = fullHistory.stream()
                        .filter(a -> a.getStudent().getId().equals(studentId))
                        .collect(java.util.stream.Collectors.toList());
            } else {
                fullHistory = java.util.Collections.emptyList();
            }

            totalItems = fullHistory.size();
            totalPages = (int) Math.ceil((double) totalItems / size);

            // Sublist for current page
            int start = Math.min(page * size, totalItems);
            int end = Math.min(start + size, totalItems);
            history = fullHistory.subList(start, end);

        } else {
            // Admin View: Use efficient DB Pagination
            org.springframework.data.domain.Page<Attendance> attendancePage = attendanceService
                    .getAttendanceBySubjectPaginated(subject.getName(), page, size);
            history = attendancePage.getContent();
            totalItems = (int) attendancePage.getTotalElements();
            totalPages = attendancePage.getTotalPages();
        }

        // Fetch student count for this year
        int studentCount = studentService.getStudentsByYear(subject.getYear()).size();

        model.addAttribute("subject", subject);
        model.addAttribute("attendances", history);
        model.addAttribute("studentCount", studentCount);
        model.addAttribute("activePage", "attendance");

        // Pagination Attributes
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("totalItems", totalItems);

        // Pagination Attributes
        model.addAttribute("currentPage", page);
        model.addAttribute("pageSize", size);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("totalItems", totalItems);

        if ("XMLHttpRequest".equals(requestedWith)) {
            return "subject_attendance_history :: attendanceTable";
        }

        return "subject_attendance_history";
    }

    @GetMapping("/subject/{id}/take")
    public String takeAttendancePage(@PathVariable Long id, Model model) {
        com.example.studentmanagement.entity.Subject subject = subjectService.getSubjectById(id);
        if (subject == null) {
            return "redirect:/attendance";
        }

        // Fetch students in the same year as the subject
        java.util.List<com.example.studentmanagement.entity.Student> students = studentService
                .getStudentsByYear(subject.getYear());

        model.addAttribute("subject", subject);
        model.addAttribute("students", students);
        model.addAttribute("activePage", "attendance");
        return "subject_attendance";
    }

    @PostMapping("/subject/{id}/save")
    public String saveSubjectAttendance(@PathVariable Long id,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam java.util.Map<String, String> allParams,
            Model model) {
        com.example.studentmanagement.entity.Subject subject = subjectService.getSubjectById(id);
        if (subject == null) {
            return "redirect:/attendance";
        }

        if (date == null) {
            date = LocalDate.now();
        }

        System.out.println("DEBUG: Saving Attendance for Subject: " + subject.getName());
        System.out.println("DEBUG: Date: " + date);
        System.out.println("DEBUG: Params size: " + allParams.size());

        // Iterate over params to find status_ fields
        for (java.util.Map.Entry<String, String> entry : allParams.entrySet()) {
            if (entry.getKey().startsWith("status_")) {
                try {
                    String studentIdStr = entry.getKey().substring(7); // remove "status_"
                    Long studentId = Long.parseLong(studentIdStr);
                    String status = entry.getValue();
                    String note = allParams.get("note_" + studentId);

                    System.out.println("DEBUG: Processing Student ID: " + studentId + " Status: " + status);

                    com.example.studentmanagement.entity.Student student = studentService.getStudentById(studentId);
                    if (student != null) {
                        attendanceService.saveOrUpdateAttendance(student, date, status, subject.getName(), note);
                    } else {
                        System.out.println("DEBUG: Student not found for ID: " + studentId);
                    }
                } catch (NumberFormatException e) {
                    System.out.println("DEBUG: Invalid number format for key: " + entry.getKey());
                }
            }
        }

        return "redirect:/attendance/subject/" + id;
    }

    @RequestMapping(value = "/subject/{subjectId}/delete/{id}", method = { RequestMethod.GET, RequestMethod.POST })
    public String deleteSubjectAttendance(@PathVariable Long subjectId, @PathVariable Long id,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        try {
            attendanceService.deleteAttendance(id);
            redirectAttributes.addFlashAttribute("success", "Attendance record deleted successfully.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error deleting attendance record: " + e.getMessage());
        }
        return "redirect:/attendance/subject/" + subjectId;
    }
}
