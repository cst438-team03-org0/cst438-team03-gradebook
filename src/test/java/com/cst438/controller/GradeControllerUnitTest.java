package com.cst438.controller;

import com.cst438.domain.*;
import com.cst438.dto.GradeDTO;
import com.cst438.dto.LoginDTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.sql.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Unit tests for GradeController
// Tests getAssignmentGrades and updateGrades endpoints
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class GradeControllerUnitTest {

    @Autowired
    private WebTestClient client;

    @Autowired
    private GradeRepository gradeRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private SectionRepository sectionRepository;

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    public void cleanup() {
        gradeRepository.deleteAll();
        assignmentRepository.deleteAll();
        enrollmentRepository.deleteAll();
    }

    // Test that an instructor can retrieve grades for their own assignment,
    // and that a Grade entity is auto-created if one doesn't exist yet
    @Test
    public void testGetAssignmentGrades() {
        // login as instructor to get JWT token
        EntityExchangeResult<LoginDTO> login_dto =  client.get().uri("/login")
                .headers(headers -> headers.setBasicAuth("ted@csumb.edu", "ted"))
                .exchange()
                .expectStatus().isOk()
                .expectBody(LoginDTO.class).returnResult();

        String jwt = login_dto.getResponseBody().jwt();
        assertNotNull(jwt);

        // get the existing section teds cst489
        Section section = sectionRepository.findById(1).orElse(null);
        assertNotNull(section);

        // create a new assignment for this section
        Assignment assignment = new Assignment();
        assignment.setTitle("Homework 1");
        assignment.setSection(section);
        assignment.setDueDate(Date.valueOf("2026-10-01"));
        assignmentRepository.save(assignment);

        // Create the enrollment for the student
        Enrollment enrollment = new Enrollment();
        enrollment.setEnrollmentId(2001);
        enrollment.setSection(section);
        enrollment.setStudent(userRepository.findByEmail("sam@csumb.edu"));
        enrollmentRepository.save(enrollment);

        // call the getAssignmentGrades endpoint
        EntityExchangeResult<List<GradeDTO>> result = client.get()
                .uri("/assignments/{assignmentId}/grades", assignment.getAssignmentId())
                .headers(headers -> headers.setBearerAuth(jwt))
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(GradeDTO.class).returnResult();

        // verify that the response contains a GradeDTO for the student with null score
        List<GradeDTO> gradeDTOs = result.getResponseBody();
        assertNotNull(gradeDTOs);
        assertEquals(1, gradeDTOs.size());

        GradeDTO gradeDTO = gradeDTOs.get(0);
        assertEquals("sam@csumb.edu", gradeDTO.studentEmail());
        assertNull(gradeDTO.score());
    }

    // Test that an instructor can update a student's grade for an assignment
    @Test
    public void testUpdateGrades() {
        // Login as instructor to get JWT token
        EntityExchangeResult<LoginDTO> login_dto =  client.get().uri("/login")
                .headers(headers -> headers.setBasicAuth("ted@csumb.edu", "ted"))
                .exchange()
                .expectStatus().isOk()
                .expectBody(LoginDTO.class).returnResult();

        String jwt = login_dto.getResponseBody().jwt();
        assertNotNull(jwt);

        // get the existing section teds cst489
        Section section = sectionRepository.findById(1).orElse(null);
        assertNotNull(section);

        // create a new assignment for this section
        Assignment assignment = new Assignment();
        assignment.setTitle("Homework 1");
        assignment.setSection(section);
        assignment.setDueDate(Date.valueOf("2026-10-01"));
        assignmentRepository.save(assignment);

        // Create the enrollment for the student
        Enrollment enrollment = new Enrollment();
        enrollment.setEnrollmentId(2002);
        enrollment.setSection(section);
        enrollment.setStudent(userRepository.findByEmail("sam@csumb.edu"));
        enrollmentRepository.save(enrollment);

        // create grade for student
        Grade grade = new Grade();
        grade.setAssignment(assignment);
        grade.setEnrollment(enrollment);
        grade.setScore(85);
        grade = gradeRepository.save(grade);

        // call the updateGrades endpoint to change the score to 90
        GradeDTO gradeDTO = new GradeDTO(grade.getGradeId(), "sam", "sam@csumb.edu", "Homework 1", "cst489", 1, 90);

        client.put()
                .uri("/grades")
                .headers(headers -> {
                    headers.setBearerAuth(jwt);
                    headers.setContentType(MediaType.APPLICATION_JSON);
                })
                .bodyValue(List.of(gradeDTO))
                .exchange()
                .expectStatus().isOk();

        // verify that the grade score was updated in the database
        Grade updated = gradeRepository.findById(grade.getGradeId()).orElse(null);
        assertNotNull(updated);
        assertEquals(90, updated.getScore());
    }

    // Test that a student non-instructor cannot access the instructor-only
    // getAssignmentGrades endpoint, and is rejected with FORBIDDEN
    @Test
    public void testGetAssignmentGrades_StudentForbidden() {
        // login as sam, a student
        EntityExchangeResult<LoginDTO> login_dto = client.get().uri("/login")
                .headers(headers -> headers.setBasicAuth("sam@csumb.edu", "sam"))
                .exchange()
                .expectStatus().isOk()
                .expectBody(LoginDTO.class).returnResult();

        String studentJwt = login_dto.getResponseBody().jwt();
        assertNotNull(studentJwt);

        // get the existing section, create an assignment
        Section section = sectionRepository.findById(1).orElse(null);
        assertNotNull(section);

        Assignment assignment = new Assignment();
        assignment.setTitle("Homework 1");
        assignment.setSection(section);
        assignment.setDueDate(Date.valueOf("2026-10-01"));
        assignmentRepository.save(assignment);

        // attempt to call the endpoint as a student, expect FORBIDDEN
        client.get()
                .uri("/assignments/{assignmentId}/grades", assignment.getAssignmentId())
                .headers(headers -> headers.setBearerAuth(studentJwt))
                .exchange()
                .expectStatus().isForbidden();
    }

}
