package com.cst438.controller;

import com.cst438.domain.*;
import com.cst438.dto.GradeDTO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@RestController
public class GradeController {
    private final AssignmentRepository assignmentRepository;
    private final GradeRepository gradeRepository;

    public GradeController(
            AssignmentRepository assignmentRepository,
            GradeRepository gradeRepository
    ) {
        this.assignmentRepository = assignmentRepository;
        this.gradeRepository = gradeRepository;
    }

    @PreAuthorize("hasAuthority('SCOPE_ROLE_INSTRUCTOR')")
    @GetMapping("/assignments/{assignmentId}/grades")
    public List<GradeDTO> getAssignmentGrades(@PathVariable("assignmentId") int assignmentId, Principal principal) {
        Assignment assignment = assignmentRepository.findById(assignmentId).orElse(null);
        // If assignment is null throw HttpStatus.NOT_FOUND error
        if (assignment == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Assignment not found");
        }
        // Check that the Section of the assignment belongs to the logged in instructor
        if (!assignment.getSection().getInstructorEmail().equals(principal.getName())) {
            // Throw error if logged in instructor isn't the owner of the section
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "not authorized");
        }
        // Get enrolled student list from assignment section
        List<Enrollment> enrolledStudents = assignment.getSection().getEnrollments();

        // List to hold the DTOs
        List<GradeDTO> result = new ArrayList<>();

        // Loop to find or create grades for each enrolled student
        for (Enrollment enrollment : enrolledStudents) {
            // Check if grade entity exists for students
            Grade grade = gradeRepository.findByStudentEmailAndAssignmentId(enrollment.getStudent().getEmail(), assignmentId);
            if (grade == null) {
                // Create new grade entity with null score
                grade = new Grade();
                grade.setEnrollment(enrollment);
                grade.setAssignment(assignment);
                gradeRepository.save(grade);
            }
            // Create GradeDTO and add to result list
            result.add(new GradeDTO(
                    grade.getGradeId(),
                    enrollment.getStudent().getName(),
                    enrollment.getStudent().getEmail(),
                    assignment.getTitle(),
                    assignment.getSection().getCourse().getCourseId(),
                    assignment.getSection().getSectionId(),
                    grade.getScore()
            ));
        }

        return result;
    }


    @PutMapping("/grades")
    @PreAuthorize("hasAuthority('SCOPE_ROLE_INSTRUCTOR')")
    public void updateGrades(@Valid @RequestBody List<GradeDTO> dtoList, Principal principal) {
        List<Grade> validateGrades = new ArrayList<>();
        // for each GradeDTO
        for (GradeDTO dto : dtoList) {
            Grade grade = gradeRepository.findById(dto.gradeId()).orElse(null);
            // If grade is null throw error
            if (grade == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Grade not found");
            }
            // check that the logged in instructor is the owner of the section
            if (!grade.getAssignment().getSection().getInstructorEmail().equals(principal.getName())) {
                // Throw error if logged in instructor isn't the owner of the section
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "not authorized");
            }
            // update the assignment score
            grade.setScore(dto.score());
            validateGrades.add(grade);
        }
        // save the updated grades to the database
        for (Grade grade : validateGrades) {
            gradeRepository.save(grade);
        }
    }
}
