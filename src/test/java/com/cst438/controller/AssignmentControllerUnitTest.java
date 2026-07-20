package com.cst438.controller;

import com.cst438.domain.*;
import com.cst438.dto.AssignmentDTO;
import com.cst438.dto.LoginDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.sql.Date;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
public class AssignmentControllerUnitTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private SectionRepository sectionRepository;

    @Autowired
    private AssignmentRepository assignmentRepository;

    @Autowired
    private GradeRepository gradeRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    private String instructorToken;
    private String studentToken;

    @BeforeEach
    public void setup() {
        instructorToken = login("ted@csumb.edu", "ted");
        studentToken = login("sam@csumb.edu", "sam");
    }

    @AfterEach
    public void cleanup() {
        gradeRepository.deleteAll();
        assignmentRepository.deleteAll();
        enrollmentRepository.deleteAll();
    }

    private String login(String email, String password) {
        return webTestClient.get()
                .uri("/login")
                .headers(headers -> headers.setBasicAuth(email, password))
                .exchange()
                .expectStatus().isOk()
                .expectBody(LoginDTO.class)
                .returnResult()
                .getResponseBody()
                .jwt();
    }

    @Test
    public void testGetSectionsForInstructor() {
        webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/sections")
                        .queryParam("year", 2026)
                        .queryParam("semester", "Fall")
                        .build())
                .headers(headers -> headers.setBearerAuth(instructorToken))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].secNo").isEqualTo(1)
                .jsonPath("$[0].courseId").isEqualTo("cst489")
                .jsonPath("$[0].instructorEmail").isEqualTo("ted@csumb.edu");
    }

    @Test
    public void testGetAssignmentsForSection() {
        Section section = sectionRepository.findById(1).orElseThrow();

        Assignment assignment = new Assignment();
        assignment.setTitle("Homework A");
        assignment.setDueDate(Date.valueOf("2026-09-01"));
        assignment.setSection(section);
        assignmentRepository.save(assignment);

        webTestClient.get()
                .uri("/sections/1/assignments")
                .headers(headers -> headers.setBearerAuth(instructorToken))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].title").isEqualTo("Homework A")
                .jsonPath("$[0].courseId").isEqualTo("cst489");
    }

    @Test
    public void testCreateAssignment() {
        AssignmentDTO dto = new AssignmentDTO(
                0,
                "Homework 1",
                "2026-09-01",
                "cst489",
                1,
                1
        );

        webTestClient.post()
                .uri("/assignments")
                .headers(headers -> {
                    headers.setBearerAuth(instructorToken);
                    headers.setContentType(MediaType.APPLICATION_JSON);
                })
                .bodyValue(dto)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isNumber()
                .jsonPath("$.title").isEqualTo("Homework 1")
                .jsonPath("$.secNo").isEqualTo(1);
    }

    @Test
    public void testUpdateAssignment() {
        Section section = sectionRepository.findById(1).orElseThrow();

        Assignment assignment = new Assignment();
        assignment.setTitle("Old Title");
        assignment.setDueDate(Date.valueOf("2026-09-01"));
        assignment.setSection(section);
        assignment = assignmentRepository.save(assignment);

        AssignmentDTO dto = new AssignmentDTO(
                assignment.getAssignmentId(),
                "Updated Title",
                "2026-09-15",
                "cst489",
                section.getSectionId(),
                section.getSectionNo()
        );

        webTestClient.put()
                .uri("/assignments")
                .headers(headers -> {
                    headers.setBearerAuth(instructorToken);
                    headers.setContentType(MediaType.APPLICATION_JSON);
                })
                .bodyValue(dto)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(assignment.getAssignmentId())
                .jsonPath("$.title").isEqualTo("Updated Title")
                .jsonPath("$.dueDate").isEqualTo("2026-09-15");

        Assignment updated = assignmentRepository.findById(assignment.getAssignmentId()).orElseThrow();
        assertEquals("Updated Title", updated.getTitle());
    }

    @Test
    public void testDeleteAssignment() {
        Section section = sectionRepository.findById(1).orElseThrow();

        Assignment assignment = new Assignment();
        assignment.setTitle("To Delete");
        assignment.setDueDate(Date.valueOf("2026-09-20"));
        assignment.setSection(section);
        assignment = assignmentRepository.save(assignment);

        int assignmentId = assignment.getAssignmentId();

        webTestClient.delete()
                .uri("/assignments/" + assignmentId)
                .headers(headers -> headers.setBearerAuth(instructorToken))
                .exchange()
                .expectStatus().isOk();

        Optional<Assignment> deleted = assignmentRepository.findById(assignmentId);
        assertTrue(deleted.isEmpty());
    }

    @Test
    public void testGetStudentAssignments() {
        Section section = sectionRepository.findById(1).orElseThrow();
        User student = userRepository.findByEmail("sam@csumb.edu");

        Enrollment enrollment = new Enrollment();
        enrollment.setEnrollmentId(1001);
        enrollment.setSection(section);
        enrollment.setStudent(student);
        enrollment.setGrade(null);
        enrollmentRepository.save(enrollment);

        Assignment assignment = new Assignment();
        assignment.setTitle("Student Homework");
        assignment.setDueDate(Date.valueOf("2026-10-01"));
        assignment.setSection(section);
        assignment = assignmentRepository.save(assignment);

        Grade grade = new Grade();
        grade.setAssignment(assignment);
        grade.setEnrollment(enrollment);
        grade.setScore(95);
        gradeRepository.save(grade);

        webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/assignments")
                        .queryParam("year", 2026)
                        .queryParam("semester", "Fall")
                        .build())
                .headers(headers -> headers.setBearerAuth(studentToken))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].title").isEqualTo("Student Homework")
                .jsonPath("$[0].score").isEqualTo(95)
                .jsonPath("$[0].courseId").isEqualTo("cst489")
                .jsonPath("$.length()").isEqualTo(1);
    }
}