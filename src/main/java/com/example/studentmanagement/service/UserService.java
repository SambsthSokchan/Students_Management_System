package com.example.studentmanagement.service;

import com.example.studentmanagement.entity.User;
import com.example.studentmanagement.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private com.example.studentmanagement.service.StudentService studentService;

    public void saveUser(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        // Default role if not set
        if (user.getRole() == null || user.getRole().isEmpty()) {
            user.setRole("USER");
        }
        userRepository.save(user);

        // Auto-create Student Record for ROLE_USER
        if ("USER".equals(user.getRole())) {
            if (studentService.getStudentByEmail(user.getEmail()).isEmpty()) {
                com.example.studentmanagement.entity.Student student = new com.example.studentmanagement.entity.Student();
                student.setEmail(user.getEmail());
                student.setFirstName(user.getUsername()); // Default to username for now
                student.setLastName("(User)");
                student.setStudentId("S" + System.currentTimeMillis() % 100000); // Simple ID generation
                student.setGrade("10"); // Default grade
                student.setDepartment("General");
                student.setEnrollmentDate(java.time.LocalDate.now());
                student.setStatus("Active");
                studentService.saveStudent(student);
            }
        }
    }

    public User findByUsername(String username) {
        return userRepository.findByUsername(username).orElse(null);
    }

    private final String UPLOAD_DIR = "uploads/";

    public void updateUser(Long id, String email, String newPassword,
            org.springframework.web.multipart.MultipartFile file) throws java.io.IOException {
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));
        user.setEmail(email);
        if (newPassword != null && !newPassword.isEmpty()) {
            user.setPassword(passwordEncoder.encode(newPassword));
        }

        if (file != null && !file.isEmpty()) {
            String fileName = id + "_" + file.getOriginalFilename();
            java.nio.file.Path uploadPath = java.nio.file.Paths.get(UPLOAD_DIR);

            if (!java.nio.file.Files.exists(uploadPath)) {
                java.nio.file.Files.createDirectories(uploadPath);
            }

            try (java.io.InputStream inputStream = file.getInputStream()) {
                java.nio.file.Path filePath = uploadPath.resolve(fileName);
                java.nio.file.Files.copy(inputStream, filePath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                user.setProfilePicture("/uploads/" + fileName);
            }
        }

        userRepository.save(user);
    }
}
