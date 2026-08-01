package com.cst438.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.cst438.domain.Course;
import com.cst438.domain.Enrollment;
import com.cst438.domain.Section;
import com.cst438.domain.Term;
import com.cst438.domain.User;
import com.cst438.domain.TermRepository;
import com.cst438.domain.CourseRepository;
import com.cst438.domain.SectionRepository;
import com.cst438.domain.UserRepository;
import com.cst438.domain.EnrollmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT, properties = {"server.port=8081"})
public class InstructorAssignmentFlowTest {

    private WebDriver driver;
    private WebDriverWait wait;

    @Autowired
    private TermRepository termRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private SectionRepository sectionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    private final String FRONTEND_URL = "http://localhost:5174";
    private final String INSTRUCTOR_EMAIL = "ted@csumb.edu";
    private final String INSTRUCTOR_PASSWORD = "ted2025";

@BeforeEach
    public void setUp() {
        // --- 1. DATA SEEDING FOR 2026 FALL & CST599 ---

        // Ensure Term 2026 Fall exists
        Term fall2026 = termRepository.findByYearAndSemester(2026, "Fall");
        if (fall2026 == null) {
            fall2026 = new Term();
            fall2026.setYear(2026);
            fall2026.setSemester("Fall");
            fall2026 = termRepository.save(fall2026);
        }

        // Ensure Course CST599 exists
        Course cst599 = courseRepository.findById("cst599").orElse(null);
        if (cst599 == null) {
            cst599 = new Course();
            cst599.setCourseId("cst599");
            cst599.setTitle("Advanced Software Engineering");
            cst599.setCredits(4);
            cst599 = courseRepository.save(cst599);
        }

        // Ensure Section for CST599 in 2026 Fall exists
        Section section = sectionRepository.findByCourseAndTerm(cst599, fall2026);
        if (section == null) {
            section = new Section();
           section.setCourse(cst599);
            section.setSectionId(101);
            section.setSectionNo(1);
            section.setTerm(fall2026);
            section.setBuilding("90");
            section.setRoom("B104");
            section.setTimes("W F 10-11");
            section.setInstructorEmail(INSTRUCTOR_EMAIL);
            section = sectionRepository.save(section);
        }

        // Seed 3 Enrolled Students if not already enrolled
        for (int i = 1; i <= 3; i++) {
            String studentEmail = "student" + i + "@csumb.edu";
            
            // Check if user exists
            User studentUser = userRepository.findByEmail(studentEmail);
            if (studentUser == null) {
                studentUser = new User();
              // --- ADD THIS LINE to guarantee a unique ID ---
            studentUser.setId(100 + i); 
            // ----------------------------------------------
            studentUser.setName("Student " + i);
            studentUser.setEmail(studentEmail);
            studentUser.setPassword("password");
            studentUser.setType("STUDENT");
            
            studentUser = userRepository.save(studentUser); 
        }
            // Check if student is enrolled in this section
boolean isEnrolled = enrollmentRepository.existsByStudentAndSection(studentUser, section);
            if (!isEnrolled) {
            Enrollment enrollment = new Enrollment();
            
            // --- MANUAL ID SETTING FOR ENROLLMENT ---
            enrollment.setEnrollmentId(100 + i); 
            
            enrollment.setStudent(studentUser);
            enrollment.setSection(section);
            enrollmentRepository.save(enrollment);
        }
        }

        // --- 2. SELENIUM SETUP ---
        System.setProperty("webdriver.chrome.driver", "C:\\tmp\\chromedriver-win64\\chromedriver.exe");
        ChromeOptions options = new ChromeOptions();
        // options.addArguments("--headless");
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }
    @AfterEach
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    public void testInstructorAssignmentFlow() throws Exception {
        String randomTitle = "Test Assignment " + UUID.randomUUID().toString().substring(0, 8);
        String dueDate = "10/15/2026"; // Matches Fall 2025 term window

        //  Log in as instructor
        driver.get(FRONTEND_URL);

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("email"))).sendKeys(INSTRUCTOR_EMAIL);
        driver.findElement(By.id("password")).sendKeys(INSTRUCTOR_PASSWORD);
        driver.findElement(By.id("loginButton")).click();

        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("h2"), "Instructor Sections"));

        // Query 2025 Fall
        WebElement yearInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("yearInput")));
        yearInput.clear();
        yearInput.sendKeys("2026"); // DEBUG

        Select semesterSelect = new Select(driver.findElement(By.id("semesterSelect")));
        semesterSelect.selectByVisibleText("Fall");

        driver.findElement(By.id("fetchSectionsButton")).click();

        // Find row for CST599 and click Assignments  // DEBUG
        wait.until(ExpectedConditions.numberOfElementsToBeMoreThan(By.tagName("tr"), 1));
        WebElement cst599Row = findRowByCellText("cst599");
        assertTrue(cst599Row != null, "CST599 row should be present");

        WebElement assignmentsLink = cst599Row.findElement(By.linkText("Assignments"));
        assignmentsLink.click();

        // Add a new assignment
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("addAssignmentButton"))).click();

        WebElement titleInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("titleInput")));
        titleInput.clear();
        titleInput.sendKeys(randomTitle);

        WebElement dueDateInput = driver.findElement(By.id("dueDateInput"));
        dueDateInput.clear();
        dueDateInput.sendKeys(dueDate);

        driver.findElement(By.id("saveButton")).click();

        // Wait until modal disappears
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.id("addAssignmentDialog")));

        //  Verify the assignment is added to the table
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("tbody"), randomTitle));
        WebElement assignmentRow = findRowByCellText(randomTitle);
        assertTrue(assignmentRow != null, "New assignment row wasn't found after the save!");

        // Open grading dialog
        WebElement gradeButton = assignmentRow.findElement(By.xpath(".//button[contains(text(),'Grade')]"));
        gradeButton.click();

        // --- PAUSE ---
        try { Thread.sleep(5000); } catch (InterruptedException e) { e.printStackTrace(); }
        // -------------------

   
        // Enter scores 60, 88, 98 for the 3 enrolled students
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("scoreInput-0")));
        setScoreInput("0", "60");
        setScoreInput("1", "88");
        setScoreInput("2", "98");

        driver.findElement(By.id("saveGradesButton")).click();
        // Wait for save to complete before closing
        wait.until(ExpectedConditions.elementToBeClickable(By.id("saveGradesButton")));
        driver.findElement(By.id("closeGradesButton")).click();

        // Wait until grading dialog closes
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.id("gradeDialog")));

        // Re-open grading dialog and verify scores
        assignmentRow = findRowByCellText(randomTitle);
        gradeButton = assignmentRow.findElement(By.xpath(".//button[contains(text(),'Grade')]"));
        gradeButton.click();

       // wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("gradeDialog")));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("scoreInput-0")));

        assertEquals("60", getScoreInputValue("0"), "Score for student 0 should be 60");
        assertEquals("88", getScoreInputValue("1"), "Score for student 1 should be 88");
        assertEquals("98", getScoreInputValue("2"), "Score for student 2 should be 98");

        // Lastly close dialog
        driver.findElement(By.id("closeGradesButton")).click();
    }

    private WebElement findRowByCellText(String text) {
        List<WebElement> rows = driver.findElements(By.tagName("tr"));
        for (WebElement row : rows) {
            if (row.getText().toLowerCase().contains(text.toLowerCase())) {
                return row;
            }
        }
        return null;
    }

    private void setScoreInput(String cellId, String value) {
        WebElement scoreInput = driver.findElement(By.id("scoreInput-" + cellId));
        scoreInput.click();
        scoreInput.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        scoreInput.sendKeys(value);
    }

    private String getScoreInputValue(String cellId) {
        WebElement scoreInput = driver.findElement(By.id("scoreInput-" + cellId));
        return scoreInput.getAttribute("value");
    }
}