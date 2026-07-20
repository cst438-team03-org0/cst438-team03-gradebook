package com.cst438.controller;

import com.cst438.domain.*;
import com.cst438.dto.AssignmentDTO;
import com.cst438.dto.AssignmentStudentDTO;
import com.cst438.dto.SectionDTO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.server.ResponseStatusException;


import java.security.Principal;
import java.sql.Date;
import java.util.ArrayList;
import java.util.List;

@RestController
public class AssignmentController {
// This is how the controller gets access to the database
    private final SectionRepository sectionRepository;
    private final AssignmentRepository assignmentRepository;
    private final GradeRepository gradeRepository;
    private final UserRepository userRepository;

    public AssignmentController(
            SectionRepository sectionRepository,
            AssignmentRepository assignmentRepository,
            GradeRepository gradeRepository,
            UserRepository userRepository
    ) {
        this.sectionRepository = sectionRepository;
        this.assignmentRepository = assignmentRepository;
        this.gradeRepository = gradeRepository;
        this.userRepository = userRepository;
    }

    // get Sections for an instructor
    @GetMapping("/sections")
    @PreAuthorize("hasAuthority('SCOPE_ROLE_INSTRUCTOR')")
    public List<SectionDTO> getSectionsForInstructor(
            @RequestParam("year") int year ,
            @RequestParam("semester") String semester,
            Principal principal)  {

        // return the Sections that have instructorEmail for the 
		// logged in instructor user for the given term.
        String instructorEmail = principal.getName();
        User instructor = userRepository.findByEmail(instructorEmail);

        if (instructor == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Instructor not found");
        }
// Returns all course sections taught by the instructor for the specified year and semester.
        List<Section> sections = sectionRepository.findByInstructorEmailAndYearAndSemester(instructorEmail, year, semester);
        List<SectionDTO> sectionDTOs = new ArrayList<>();
        for (Section section : sections) {
         // Based on the retrieved sections, create SectionDTO objects and add them to the list.
            sectionDTOs.add(new SectionDTO(
                section.getSectionNo(),
                section.getTerm().getYear(),
                section.getTerm().getSemester(),
                section.getCourse().getCourseId(),
                section.getCourse().getTitle(),
                section.getSectionId(),
                section.getBuilding(),
                section.getRoom(),
                section.getTimes(),
                instructor.getName(),
                instructor.getEmail()
            ));
        }
        return sectionDTOs;
    }

    // instructor lists assignments for a section.
    @GetMapping("/sections/{secNo}/assignments")
    @PreAuthorize("hasAuthority('SCOPE_ROLE_INSTRUCTOR')")
    public List<AssignmentDTO> getAssignments(
            @PathVariable("secNo") int secNo,
            Principal principal) {

        // verify that user is the instructor for the section
        //  return list of assignments for the Section
        String instructorEmail = principal.getName();
        Section section = sectionRepository.findById(secNo).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Section not found"));

        if (!section.getInstructorEmail().equals(instructorEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is not the instructor for this section");
        }
        List<AssignmentDTO> result = new ArrayList<>();
        for(Assignment assignment : section.getAssignments()) {
            result.add(new AssignmentDTO(
                assignment.getAssignmentId(),
                assignment.getTitle(),
                assignment.getDueDate().toString(),
                section.getCourse().getCourseId(),
                section.getSectionId(),
                section.getSectionNo()
                
            ));
        }
        return result;
    }


    @PostMapping("/assignments")
    @PreAuthorize("hasAuthority('SCOPE_ROLE_INSTRUCTOR')")
    public AssignmentDTO createAssignment(
            @Valid @RequestBody AssignmentDTO dto,
            Principal principal) {
        
        //  user must be the instructor for the Section

		//  check that assignment dueDate is between start date and 
		//  end date of the term
		//  create and save an Assignment entity
        //  return AssignmentDTO with database generated primary key
   
                String email = principal.getName();

                Section section = sectionRepository.findById(dto.secNo())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Section not found"));

                        if (!section.getInstructorEmail().equals(email)) {
                            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is not the instructor for this section");
                        }

                        Date dueDate;
                        try {
                            dueDate = Date.valueOf(dto.dueDate());
                        } catch (IllegalArgumentException e) {
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid due date format");
                        }
                        if (dueDate.before(section.getTerm().getStartDate()) || dueDate.after(section.getTerm().getEndDate())) {
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Due date must be between term start and end dates");
                        }   
                        Assignment assignment = new Assignment();
                        assignment.setTitle(dto.title());
                        assignment.setDueDate(dueDate);
                        assignment.setSection(section);

                        assignment = assignmentRepository.save(assignment);

                        return new AssignmentDTO(
                            assignment.getAssignmentId(),
                            assignment.getTitle(),
                            assignment.getDueDate().toString(),
                            section.getCourse().getCourseId(),
                            section.getSectionId(),
                            section.getSectionNo()
                        );

    }


    @PutMapping("/assignments")
    @PreAuthorize("hasAuthority('SCOPE_ROLE_INSTRUCTOR')")
    public AssignmentDTO updateAssignment(@Valid @RequestBody AssignmentDTO dto, Principal principal) {
        //  update Assignment Entity.  only title and dueDate fields can be changed.
        //  user must be instructor of the Section
        String email = principal.getName();

        Assignment assignment = assignmentRepository.findById(dto.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assignment not found"));

        Section section = assignment.getSection();
        if (!section.getInstructorEmail().equals(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is not the instructor for this section");
        }
        //Validation for due date format and range
        Date dueDate;
        try {
            dueDate = Date.valueOf(dto.dueDate());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid due date format");
        }
        if (dueDate.before(section.getTerm().getStartDate()) || dueDate.after(section.getTerm().getEndDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Due date must be between term start and end dates");
        }

        assignment.setTitle(dto.title());
        assignment.setDueDate(dueDate);
        assignment = assignmentRepository.save(assignment);
// Return the updated AssignmentDTO
        return new AssignmentDTO(
                assignment.getAssignmentId(),
                assignment.getTitle(),
                assignment.getDueDate().toString(),
                section.getCourse().getCourseId(),
                section.getSectionId(),
                section.getSectionNo()
        );
    }


    @DeleteMapping("/assignments/{assignmentId}")
    @PreAuthorize("hasAuthority('SCOPE_ROLE_INSTRUCTOR')")
    public void deleteAssignment(@PathVariable("assignmentId") int assignmentId, Principal principal) {
        // verify that user is the instructor of the section
       
        String email = principal.getName();

        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assignment not found"));
        Section section = assignment.getSection();
        if (!section.getInstructorEmail().equals(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not the instructor of this section");
        }
        assignmentRepository.delete(assignment); // delete the Assignment entity
    }

    // student lists their assignments/grades  ordered by due date
    @GetMapping("/assignments")
    @PreAuthorize("hasAuthority('SCOPE_ROLE_STUDENT')")
    public List<AssignmentStudentDTO> getStudentAssignments(
            @RequestParam("year") int year,
            @RequestParam("semester") String semester,
            Principal principal) {

        //  return AssignmentStudentDTOs with scores of a 
		//  Grade entity exists.
		//  hint: use the GradeRepository findByStudentEmailAndAssignmentId
        //  If assignment has not been graded, return a null score.

        String studentEmail = principal.getName();
      // Get all assignments for the student in the specified year and semester
        List<Assignment> assignments = 
        assignmentRepository.findByStudentEmailAndYearAndSemester(studentEmail, year, semester);
        List<AssignmentStudentDTO> result = new ArrayList<>();
// // Look up the grade for each assignment and create AssignmentStudentDTO objects with the score (or null if not graded)
        for (Assignment assignment : assignments) {
            Grade grade = gradeRepository.findByStudentEmailAndAssignmentId(studentEmail, assignment.getAssignmentId());
            Integer score = (grade != null) ? grade.getScore() : null;
          result.add(new AssignmentStudentDTO(
                    assignment.getAssignmentId(),
                    assignment.getTitle(),
                    assignment.getDueDate(),
                    assignment.getSection().getCourse().getCourseId(),
                    assignment.getSection().getSectionId(),
                    score
            ));
        }

        return result;
    }
}