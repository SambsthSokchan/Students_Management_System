package com.example.studentmanagement.config;

import com.example.studentmanagement.entity.Attendance;
import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.entity.Subject;
import com.example.studentmanagement.entity.User;
import com.example.studentmanagement.repository.AttendanceRepository;
import com.example.studentmanagement.repository.StudentRepository;
import com.example.studentmanagement.repository.SubjectRepository;
import com.example.studentmanagement.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Configuration
public class DataSeedingConfig {

    @Bean
    public CommandLineRunner demo(SubjectRepository subjectRepository,
            StudentRepository studentRepository,
            UserRepository userRepository,
            AttendanceRepository attendanceRepository,
            PasswordEncoder passwordEncoder) {
        return (args) -> {
            try {
                System.out.println("======================================");
                System.out.println("DATA SEEDING STARTED");
                System.out.println("======================================");

                // Seed Admin User
                User admin = userRepository.findByEmail("admin@example.com").orElse(null);
                if (admin == null) {
                    admin = new User();
                    admin.setUsername("admin");
                    admin.setEmail("admin@example.com");
                }
                admin.setRole("ADMIN"); // Ensure role is set
                admin.setPassword(passwordEncoder.encode("admin")); // Password is 'admin'
                userRepository.save(admin);
                System.out.println("Seeded/Updated Admin User: admin@example.com / admin");

                // Seed Teacher User
                User teacher = userRepository.findByEmail("teacher@example.com").orElse(null);
                if (teacher == null) {
                    teacher = new User();
                    teacher.setUsername("teacher");
                    teacher.setEmail("teacher@example.com");
                }
                teacher.setRole("TEACHER"); // Ensure role is set
                teacher.setPassword(passwordEncoder.encode("teacher")); // Password is 'teacher'
                userRepository.save(teacher);
                System.out.println("Seeded/Updated Teacher User: teacher@example.com / teacher");

                // Seed Legacy Teachers (Sreng Vichet, Mom Vatanak, Keo Sopheak, Lim Solin)
                List<String> legacyTeachers = Arrays.asList("Sreng Vichet", "Mom Vatanak", "Keo Sopheak", "Lim Solin");
                for (String tName : legacyTeachers) {
                    // Changed: Remove "." from email as requested (User: "I don't need (.) in
                    // email")
                    String tEmail = tName.toLowerCase().replace(" ", "") + "@example.com";
                    User legacyTeacher = userRepository.findByEmail(tEmail).orElse(null);

                    // Check if old email format exists (with dot) and update it
                    String oldEmail = tName.toLowerCase().replace(" ", ".") + "@example.com";
                    User oldTeacher = userRepository.findByEmail(oldEmail).orElse(null);
                    if (oldTeacher != null) {
                        oldTeacher.setEmail(tEmail);
                        userRepository.save(oldTeacher);
                        System.out.println("Updated legacy teacher email from " + oldEmail + " to " + tEmail);
                        legacyTeacher = oldTeacher; // Use this as the current teacher
                    }

                    if (legacyTeacher == null) {
                        try {
                            legacyTeacher = new User();
                            legacyTeacher.setUsername(tName);
                            legacyTeacher.setEmail(tEmail);
                            legacyTeacher.setRole("TEACHER");
                            legacyTeacher.setPassword(passwordEncoder.encode("password"));
                            userRepository.save(legacyTeacher);
                            System.out.println("Seeded Legacy Teacher: " + tName);
                        } catch (Exception e) {
                            System.err.println("Could not seed legacy teacher: " + tName + " (" + e.getMessage() + ")");
                        }
                    } else if (!"TEACHER".equals(legacyTeacher.getRole())) {
                        legacyTeacher.setRole("TEACHER");
                        userRepository.save(legacyTeacher);
                        System.out.println("Updated role for Legacy Teacher: " + tName);
                    }
                }

                // Seed Specific User: BunMenghong
                User bunUser = userRepository.findByEmail("BunMenghong@gmail.com").orElse(null);
                if (bunUser == null) {
                    bunUser = new User();
                    bunUser.setUsername("BunMenghong"); // Login with username
                }
                // Always update credential/details to ensure testability
                bunUser.setEmail("BunMenghong@gmail.com"); // Link to student via email
                bunUser.setRole("USER");
                bunUser.setPassword(passwordEncoder.encode("password"));
                userRepository.save(bunUser);
                System.out.println("Seeded/Updated User: BunMenghong");

                // Seed Corresponding Student
                // Check by ID first, then by Email to avoid duplicates if auto-created
                Student bunStudent = studentRepository.findByStudentId("S999").orElse(null);
                if (bunStudent == null) {
                    bunStudent = studentRepository.findByEmail("BunMenghong@gmail.com").orElse(null);
                }

                if (bunStudent == null) {
                    bunStudent = new Student();
                    bunStudent.setStudentId("S999");
                }

                // Always update details
                if (!"S999".equals(bunStudent.getStudentId())) {
                    // If we found by email but ID was different (e.g. from auto-registration),
                    // update it for consistency
                    bunStudent.setStudentId("S999");
                }
                bunStudent.setFirstName("Bun");
                bunStudent.setLastName("Menghong");
                bunStudent.setEmail("BunMenghong@gmail.com");
                bunStudent.setGender("Male");
                bunStudent.setYear("2");
                bunStudent.setSemester("2");
                bunStudent.setDepartment("IT");
                if (bunStudent.getBirthDate() == null)
                    bunStudent.setBirthDate(LocalDate.now().minusYears(20));
                if (bunStudent.getEnrollmentDate() == null)
                    bunStudent.setEnrollmentDate(LocalDate.now());
                bunStudent.setStatus("Active");
                studentRepository.save(bunStudent);
                System.out.println("Seeded/Updated Student: Bun Menghong (S999)");

                // Cleanup Legacy/Unwanted Subjects
                List<String> unwanted = Arrays.asList(
                        "Java - Year 1", "Network - Year 1", "Database - Year 2", "Web Dev - Year 2",
                        "Mobile App - Year 3", "AI - Year 3", "Cloud Comp - Year 4", "Thesis - Year 4",
                        "Statistics", "Chemistry", "History", "Physics");
                for (String name : unwanted) {
                    Subject s = subjectRepository.findByName(name);
                    if (s != null) {
                        try {
                            subjectRepository.delete(s);
                            System.out.println("Cleaned up legacy subject: " + name);
                        } catch (Exception ex) {
                            System.err.println("Could not delete " + name + " (likely constraint violation)");
                        }
                    }
                }

                // Seed Subjects (Year 1, 2, 3, 4)
                List<Subject> subjects = Arrays.asList(
                        // Year 1 Semester 1 (5 subjects)
                        new Subject("C#", "SUB-003", "Sreng Vichet", "1", "Semester 1"),
                        new Subject("Database", "SUB-004", "Sreng Vichet", "1", "Semester 1"),
                        new Subject("Algorithms", "SUB-012", "Sreng Vichet", "1", "Semester 1"),
                        new Subject("Introduction to IT", "SUB-026", "Sreng Vichet", "1", "Semester 1"),
                        new Subject("Math for Computing", "SUB-027", "Sreng Vichet", "1", "Semester 1"),

                        // Year 1 Semester 2 (5 subjects)
                        new Subject("Web Design", "SUB-005", "Sreng Vichet", "1", "Semester 2"),
                        new Subject("Professional Ethics", "SUB-013", "Sreng Vichet", "1", "Semester 2"),
                        new Subject("English 1", "SUB-028", "Sreng Vichet", "1", "Semester 2"),
                        new Subject("Computer Fundamentals", "SUB-029", "Sreng Vichet", "1", "Semester 2"),
                        new Subject("Digital Logic", "SUB-030", "Sreng Vichet", "1", "Semester 2"),

                        // Year 2 Semester 1 (5 subjects)
                        new Subject("C++", "SUB-006", "Sreng Vichet", "2", "Semester 1"),
                        new Subject("English", "SUB-007", "Mom Vatanak", "2", "Semester 1"),
                        new Subject("Linear Algebra", "SUB-017", "Mom Vatanak", "2", "Semester 1"),
                        new Subject("Discrete Mathematics", "SUB-031", "Mom Vatanak", "2", "Semester 1"),
                        new Subject("Management Information Systems", "SUB-032", "Mom Vatanak", "2", "Semester 1"),

                        // Year 2 Semester 2 (5 subjects)
                        new Subject("Data Structures", "SUB-018", "Mom Vatanak", "2", "Semester 2"),
                        new Subject("Computer Arch", "SUB-019", "Mom Vatanak", "2", "Semester 2"),
                        new Subject("Statistics", "SUB-033", "Mom Vatanak", "2", "Semester 2"),
                        new Subject("Marketing Basics", "SUB-034", "Mom Vatanak", "2", "Semester 2"),
                        new Subject("Accounting", "SUB-035", "Mom Vatanak", "2", "Semester 2"),

                        // Year 3 Semester 1 (5 subjects)
                        new Subject("Python", "SUB-008", "Keo Sopheak", "3", "Semester 1"),
                        new Subject("AI Basics", "SUB-020", "Keo Sopheak", "3", "Semester 1"),
                        new Subject("Mobile Dev", "SUB-021", "Keo Sopheak", "3", "Semester 1"),
                        new Subject("Software Engineering", "SUB-036", "Keo Sopheak", "3", "Semester 1"),
                        new Subject("Human Computer Interaction", "SUB-037", "Keo Sopheak", "3", "Semester 1"),

                        // Year 3 Semester 2 (5 subjects)
                        new Subject("Operating Systems", "SUB-009", "Keo Sopheak", "3", "Semester 2"),
                        new Subject("Networking 2", "SUB-022", "Keo Sopheak", "3", "Semester 2"),
                        new Subject("Advanced Database", "SUB-038", "Keo Sopheak", "3", "Semester 2"),
                        new Subject("Data Mining", "SUB-039", "Keo Sopheak", "3", "Semester 2"),
                        new Subject("E-Commerce", "SUB-040", "Keo Sopheak", "3", "Semester 2"),

                        // Year 4 Semester 1 (5 subjects)
                        new Subject("Project Management", "SUB-010", "Lim Solin", "4", "Semester 1"),
                        new Subject("Cloud Computing", "SUB-023", "Lim Solin", "4", "Semester 1"),
                        new Subject("Cyber Security", "SUB-024", "Lim Solin", "4", "Semester 1"),
                        new Subject("Blockchain Technology", "SUB-041", "Lim Solin", "4", "Semester 1"),
                        new Subject("Big Data Analytics", "SUB-042", "Lim Solin", "4", "Semester 1"),

                        // Year 4 Semester 2 (5 subjects)
                        new Subject("Thesis", "SUB-011", "Lim Solin", "4", "Semester 2"),
                        new Subject("Internship", "SUB-025", "Lim Solin", "4", "Semester 2"),
                        new Subject("Startup Management", "SUB-043", "Lim Solin", "4", "Semester 2"),
                        new Subject("IT Law", "SUB-044", "Lim Solin", "4", "Semester 2"),
                        new Subject("Business Strategy", "SUB-045", "Lim Solin", "4", "Semester 2"));

                for (Subject s : subjects) {
                    if (subjectRepository.findByName(s.getName()) == null) {
                        subjectRepository.save(s);
                        System.out.println("Seeded Subject: " + s.getName());
                    }
                }

                // Seed Students
                seedStudent(studentRepository, "S201", "John", "YearTwo", "Male", "s201@example.com", "2", "2"); // Set
                                                                                                                 // to
                                                                                                                 // Sem
                                                                                                                 // 2
                                                                                                                 // for
                                                                                                                 // testing
                seedStudent(studentRepository, "S301", "Alice", "YearThree", "Female", "s301@example.com", "3", "1");
                seedStudent(studentRepository, "S401", "Bob", "YearFour", "Male", "s401@example.com", "4", "1");

                // Seed 50 Khmer Students
                String[] khmerFirstNames = { "Dara", "Sokha", "Visal", "Sopheap", "Vanna", "Bopha", "Chantra", "Kanya",
                        "Rithy", "Nary", "Vibol", "Sothea", "Chenda", "Srey", "Leakhena", "Vuthy", "Samnang", "Panha",
                        "Phalla", "Sovann", "Veasna", "Soksan", "Chan", "Malis", "Kunthea", "Sokheng", "Chantou",
                        "Davy", "Sreyleak", "Piseth", "Rotha", "Sitha", "Thida", "Bora", "Chann", "Kosal", "Vireak",
                        "Sovath", "Sreymom", "Sreyneth", "Tola", "Pich", "Sela", "Sopheak", "Sros", "Vanny", "Vith",
                        "Yate", "Yim", "Yong" };
                String[] khmerLastNames = { "Sok", "Sao", "Chan", "Chea", "Heng", "Lim", "Kong", "Ouk", "Pen", "Sam",
                        "Sim", "So", "Son", "Suon", "Tang", "Te", "Tep", "Thach", "Thai", "Tim", "Tith", "Touch", "Try",
                        "Ty", "Ung", "Vong", "Vy", "Ya", "Yan", "Yim", "Yin", "Yong", "You", "Chhem", "Chhim", "Chhom",
                        "Chhon", "Chhouk", "Chhoun", "Chhay", "Chhet", "Chhieng", "Chhom", "Chhor", "Chhun", "Chhy",
                        "Chhym", "Chhyr", "Chhys", "Chhyt" };

                for (int i = 0; i < 50; i++) {
                    String studentId = "K" + String.format("%03d", i + 1); // K001, K002...
                    String firstName = khmerFirstNames[i % khmerFirstNames.length];
                    String lastName = khmerLastNames[i % khmerLastNames.length];
                    // Removed dot from email generation as requested
                    String email = firstName.toLowerCase() + lastName.toLowerCase() + (i + 1) + "@example.com";
                    String gender = (i % 2 == 0) ? "Male" : "Female";
                    String year = String.valueOf((i % 4) + 1); // Random year 1-4
                    // Changed semester logic to ensure distribution across years
                    // Previous logic (i%2) caused Year 1 to always be Sem 1, Year 2 to Sem 2, etc.
                    // New logic: Swap semester every 4 students (since year cycles every 4)
                    String semester = ((i / 4) % 2 == 0) ? "1" : "2";

                    seedStudent(studentRepository, studentId, firstName, lastName, gender, email, year, semester);
                }

                // Force update existing Khmer students to match the new distribution
                // (In case the DB is already populated with the old logic)
                List<Student> allKhmer = studentRepository.findAll();
                for (Student s : allKhmer) {
                    if (s.getStudentId().startsWith("K")) {
                        try {
                            int i = Integer.parseInt(s.getStudentId().substring(1)) - 1;
                            String correctYear = String.valueOf((i % 4) + 1);
                            String correctSemester = ((i / 4) % 2 == 0) ? "1" : "2";

                            boolean modified = false;
                            if (!s.getYear().equals(correctYear)) {
                                s.setYear(correctYear);
                                modified = true;
                            }
                            if (!s.getSemester().equals(correctSemester)) {
                                s.setSemester(correctSemester);
                                modified = true;
                            }

                            if (modified) {
                                studentRepository.save(s);
                                System.out.println("Corrected Year/Semester for: " + s.getStudentId());
                            }
                        } catch (NumberFormatException e) {
                            // Ignore if ID parse fails
                        }
                    }
                }

                // Fix existing emails (remove dots) for consistency
                List<Student> existingStudents = studentRepository.findAll();
                for (Student s : existingStudents) {
                    if (s.getEmail() != null && s.getEmail().contains("@")) {
                        String[] parts = s.getEmail().split("@");
                        if (parts.length == 2 && parts[0].contains(".")) {
                            String newLocalPart = parts[0].replace(".", "");
                            String newEmail = newLocalPart + "@" + parts[1];
                            if (!newEmail.equals(s.getEmail())) {
                                s.setEmail(newEmail);
                                studentRepository.save(s);
                                System.out.println("Updated email format for: " + s.getStudentId());
                            }
                        }
                    }
                }

                // Fix missing semester for existing students
                for (Student s : existingStudents) {
                    boolean changed = false;
                    if (s.getSemester() == null || s.getSemester().isEmpty()) {
                        s.setSemester("1");
                        changed = true;
                        System.out.println("Set default semester for: " + s.getStudentId());
                    }
                    if (s.getDepartment() == null || s.getDepartment().isEmpty()) {
                        s.setDepartment("IT");
                        changed = true;
                        System.out.println("Set default department for: " + s.getStudentId());
                    }
                    if (s.getStatus() == null || s.getStatus().isEmpty()) {
                        s.setStatus("Active");
                        changed = true;
                        System.out.println("Set default status for: " + s.getStudentId());
                    }
                    if (changed) {
                        studentRepository.save(s);
                    }
                }

                // Back-populate missing User accounts for all students
                // This ensures every student can login (e.g. BunMenghong)
                List<Student> allStudentsForUsers = studentRepository.findAll();
                for (Student s : allStudentsForUsers) {
                    if (s.getEmail() != null && userRepository.findByEmail(s.getEmail()).isEmpty()) {
                        User newUser = new User();
                        newUser.setUsername(s.getStudentId()); // Set username to Student ID (e.g. K001)
                        // If you prefer the email prefix as username:
                        // newUser.setUsername(s.getEmail().split("@")[0]);

                        newUser.setEmail(s.getEmail());
                        newUser.setPassword(passwordEncoder.encode("password")); // Default password
                        newUser.setRole("USER");
                        userRepository.save(newUser);
                        System.out.println("Created missing User account for student: " + s.getStudentId());
                    }
                }

                System.out.println("======================================");

                // Seed Attendance for all students (Previous 2 days)
                System.out.println("Seeding Attendance...");
                List<Student> allStudents = studentRepository.findAll();
                for (Student student : allStudents) {
                    List<Subject> yearSubjects = subjectRepository.findByYear(student.getYear());
                    for (Subject subject : yearSubjects) {
                        // Only seed if semester matches
                        // Subject semester: "Semester 1", Student semester: "1"
                        if (subject.getSemester() != null && student.getSemester() != null
                                && subject.getSemester().contains(student.getSemester())) {

                            // Yesterday
                            LocalDate yesterday = LocalDate.now().minusDays(1);
                            if (!attendanceRepository
                                    .findByStudentAndDateAndSubject(student, yesterday, subject.getName())
                                    .isPresent()) {
                                Attendance a1 = new Attendance(student, yesterday, "Present", subject.getName());
                                attendanceRepository.save(a1);
                            }

                            // Today
                            LocalDate today = LocalDate.now();
                            if (!attendanceRepository
                                    .findByStudentAndDateAndSubject(student, today, subject.getName())
                                    .isPresent()) {
                                // Mix it up slightly
                                String status = (Math.random() > 0.1) ? "Present" : "Absent";
                                Attendance a2 = new Attendance(student, today, status, subject.getName());
                                attendanceRepository.save(a2);
                            }
                        }
                    }
                }
                System.out.println("Seeded Attendance for " + allStudents.size() + " students.");

                System.out.println("======================================");
                System.out.println("DATA SEEDING COMPLETED");
                System.out.println("======================================");
            } catch (

            Exception e) {
                System.err.println("Seeding Error (Safe to ignore if DB exists): " + e.getMessage());
            }
        };
    }

    private void seedStudent(StudentRepository repo, String id, String first, String last, String gender, String email,
            String year, String semester) {
        if (!repo.findByStudentId(id).isPresent()) {
            Student s = new Student();
            s.setStudentId(id);
            s.setFirstName(first);
            s.setLastName(last);
            s.setGender(gender);
            s.setEmail(email);
            s.setYear(year);
            s.setSemester(semester); // Use provided semester
            s.setDepartment("IT");
            s.setBirthDate(LocalDate.now());
            s.setEnrollmentDate(LocalDate.now());
            s.setStatus("Active");
            repo.save(s);
            System.out.println("Seeded Student: " + first + " " + last);
        }
    }
}
