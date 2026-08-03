package com.cst438.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

import java.util.List;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.cst438.domain.Enrollment;
import com.cst438.domain.EnrollmentRepository;
import com.cst438.domain.Section;
import com.cst438.domain.SectionRepository;
import com.cst438.dto.LoginDTO;
import com.cst438.dto.EnrollmentDTO;
import com.cst438.domain.User;
import com.cst438.domain.UserRepository;
import com.cst438.service.RegistrarServiceProxy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
public class EnrollmentControllerUnitTest {
    @Autowired
    private WebTestClient client;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private SectionRepository sectionRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private RegistrarServiceProxy registrar;

    private String instructorToken;

    @BeforeEach
    public void setup() {
        instructorToken = login("ted@csumb.edu", "ted");

        enrollmentRepository.deleteAll();

        User student = userRepository.findByEmail("sam@csumb.edu");
        Section section = sectionRepository.findById(1).orElseThrow(() -> new RuntimeException("Section not found"));

        Enrollment e = new Enrollment();
        e.setEnrollmentId(1);
        e.setStudent(student);
        e.setSection(section);
        e.setGrade(null);

        enrollmentRepository.save(e);
    }

    private String login(String email, String password) {

        return client.get()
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
    public void testGetEnrollments() {
        client.get()
                .uri("/sections/1/enrollments")
                .headers(headers -> headers.setBearerAuth(instructorToken))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].email").isEqualTo("sam@csumb.edu")
                .jsonPath("$[0].courseId").isEqualTo("cst489")
                .jsonPath("$[0].sectionNo").isEqualTo(1);
        
        
        
    }

    @Test
    public void testUpdateEnrollmentGrade() {
        Enrollment enrollment = enrollmentRepository.findAll().iterator().next();

        EnrollmentDTO dto = new EnrollmentDTO(
            enrollment.getEnrollmentId(),
            "A", 
            enrollment.getStudent().getId(),
            enrollment.getStudent().getName(),
            enrollment.getStudent().getEmail(),
            enrollment.getSection().getCourse().getCourseId(),
            enrollment.getSection().getCourse().getTitle(),
            enrollment.getSection().getSectionId(),
            enrollment.getSection().getSectionNo(),
            enrollment.getSection().getBuilding(),
            enrollment.getSection().getRoom(),
            enrollment.getSection().getTimes(),
            enrollment.getSection().getCourse().getCredits(),
            enrollment.getSection().getTerm().getYear(),
            enrollment.getSection().getTerm().getSemester()
        );

        client.put()
                .uri("/enrollments")
                .headers(headers -> {headers.setBearerAuth(instructorToken);
                                    headers.setContentType(MediaType.APPLICATION_JSON);
                                    })
                .bodyValue(List.of(dto))
                .exchange()
                .expectStatus().isOk();

        Enrollment updatedEnrollment = enrollmentRepository.findById(enrollment.getEnrollmentId()).orElseThrow();
        
        assertEquals("A", updatedEnrollment.getGrade());

        verify(registrar).sendMessage("updateEnrollment", dto);
                                                
    }
}
 