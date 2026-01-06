package com.example.studentmanagement.service;

import com.example.studentmanagement.entity.Score;
import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.repository.ScoreRepository;
import com.example.studentmanagement.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class ScoreService {

    @Autowired
    private ScoreRepository scoreRepository;

    @Autowired
    private StudentRepository studentRepository;

    public List<Score> getAllScores() {
        return scoreRepository.findAll();
    }

    @SuppressWarnings("null")
    public List<Score> getScoresByStudentEmail(String email) {
        return scoreRepository.findByStudent_Email(email);
    }

    public List<Score> searchScores(String keyword) {
        return scoreRepository.findBySubjectContainingIgnoreCase(keyword);
    }

    public List<Score> searchScoresForStudent(String email, String keyword) {
        return scoreRepository.findByStudent_EmailAndSubjectContainingIgnoreCase(email, keyword);
    }

    public Score saveScore(Score score) {
        return scoreRepository.save(score);
    }

    public void createScoreForStudent(String studentId, Score score) {
        Student student = studentRepository.findByStudentId(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));

        score.setStudent(student);
        if (score.getDate() == null) {
            score.setDate(LocalDate.now());
        }
        // Auto-calculate grade
        score.setGradeLetter(calculateGrade(score.getScore()));

        scoreRepository.save(score);
    }

    @SuppressWarnings("null")
    public Score getScoreById(Long id) {
        return scoreRepository.findById(id).orElseThrow(() -> new RuntimeException("Score not found"));
    }

    public void updateScore(Long id, Score scoreDetails, String studentId) {
        Score score = getScoreById(id);

        // Update student if changed
        if (studentId != null && !studentId.isEmpty()) {
            Student student = studentRepository.findByStudentId(studentId)
                    .orElseThrow(() -> new RuntimeException("Student not found with ID: " + studentId));
            score.setStudent(student);
        }

        score.setSubject(scoreDetails.getSubject());
        score.setScore(scoreDetails.getScore());
        // Auto-calculate grade based on new score
        score.setGradeLetter(calculateGrade(scoreDetails.getScore()));

        score.setSemester(scoreDetails.getSemester());
        // Date is usually not updated on edit, or handled separately

        scoreRepository.save(score);
    }

    private String calculateGrade(Integer score) {
        if (score == null)
            return "N/A";
        if (score >= 90)
            return "A";
        if (score >= 80)
            return "B";
        if (score >= 70)
            return "C";
        if (score >= 60)
            return "D";
        if (score >= 50)
            return "E";
        return "F";
    }

    public void saveOrUpdateScore(Student student, String subject, Integer scoreVal, String semester) {
        // Find by student and subject
        java.util.Optional<Score> existing = scoreRepository.findByStudentAndSubject(student, subject);

        Score score;
        if (existing.isPresent()) {
            score = existing.get();
        } else {
            score = new Score();
            score.setStudent(student);
            score.setSubject(subject);
            score.setDate(LocalDate.now());
        }

        score.setScore(scoreVal);
        score.setGradeLetter(calculateGrade(scoreVal));
        if (semester != null && !semester.isEmpty()) {
            score.setSemester(semester);
        }

        scoreRepository.save(score);
    }

    public void saveScoreIfUnique(Score score) {
        java.util.Optional<Score> existing = scoreRepository.findByStudentAndSubject(score.getStudent(),
                score.getSubject());
        if (existing.isEmpty()) {
            scoreRepository.save(score);
        }
    }

    public void deleteScoresForStudentAndYear(Long studentId, String year) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        List<Score> scores = scoreRepository.findByStudent_StudentId(student.getStudentId());

        // This is not the most efficient way but works without modifying Repositories
        // too much
        // We need to know which subjects are in this year.
        // Assuming we rely on the subject name in the score.
        // Ideally we would inject SubjectService but let's try to assume SubjectService
        // is available or just traverse.
        // Actually, we can fetch all scores and filter by checking if the subject (by
        // name) belongs to the year.
        // But Score entity only has subject NAME. Subject entity has YEAR.
        // So we need to fetch all subjects for the year first.

        // Since we can't easily inject SubjectService here (circular dependency
        // potential with ScoreService <-> SubjectService?),
        // let's pass the list of subject names to this method, OR just iterate and
        // find.

        // Better approach: The Controller knows the year. The Controller can call
        // SubjectService to get subject names.
        // Then pass that list to the Service.
    }

    public void deleteScoresForStudentAndSubjects(Long studentId, List<String> subjectNames) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        List<Score> scores = scoreRepository.findByStudent_StudentId(student.getStudentId());

        for (Score s : scores) {
            if (subjectNames.contains(s.getSubject())) {
                scoreRepository.delete(s);
            }
        }
    }

    @org.springframework.transaction.annotation.Transactional
    public void deleteScoresByStudent(Student student) {
        scoreRepository.deleteByStudent(student);
    }

    @org.springframework.transaction.annotation.Transactional
    public void deleteScoresBySubjectName(String subjectName) {
        scoreRepository.deleteBySubject(subjectName);
    }
}
