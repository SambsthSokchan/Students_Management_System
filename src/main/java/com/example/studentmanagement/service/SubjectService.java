package com.example.studentmanagement.service;

import com.example.studentmanagement.entity.Subject;
import com.example.studentmanagement.repository.SubjectRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Service
@SuppressWarnings("null")
public class SubjectService {

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private ScoreService scoreService;

    @Autowired
    private AttendanceService attendanceService;

    public List<Subject> getAllSubjects() {
        return subjectRepository.findAll();
    }

    public Page<Subject> getSubjectsByYear(String year, Pageable pageable) {
        return subjectRepository.findByYear(year, pageable);
    }

    public Page<Subject> getSubjectsByYearAndSemester(String year, String semester, Pageable pageable) {
        return subjectRepository.findByYearAndSemester(year, semester, pageable);
    }

    public List<Subject> getSubjectsByYear(String year) {
        return subjectRepository.findByYear(year);
    }

    public void saveSubject(Subject subject) {
        subjectRepository.save(subject);
    }

    public void deleteSubject(Long id) {
        Subject subject = getSubjectById(id);
        if (subject != null) {
            // Cascade delete scores associated with this subject name
            scoreService.deleteScoresBySubjectName(subject.getName());
            // Cascade delete attendance
            attendanceService.deleteAttendanceBySubjectName(subject.getName());
            subjectRepository.deleteById(id);
        }
    }

    public Subject getSubjectById(Long id) {
        return subjectRepository.findById(id).orElse(null);
    }
}
