# Student Feedback System

A Spring Boot REST API for managing students and collecting subject/faculty feedback.

## Technology
- Java 17
- Spring Boot 3.3.5
- Spring Web, Spring Data JPA, Bean Validation
- H2 database (file-based local database)

## Run
1. Install JDK 17 and Maven.
2. Open this folder in IntelliJ IDEA or VS Code.
3. Run `mvn spring-boot:run`.
4. API base URL: `http://localhost:8080`.

## Main features
- Create, view, update and delete student records.
- Submit feedback with a 1–5 rating, subject, faculty name and comments.
- View all feedback, feedback by student, or feedback by subject.
- Validate rating range and required fields.
- H2 database console at `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/studentfeedback`, username `sa`, blank password).

## API examples

### Add a student
`POST /api/students`
```json
{
  "name": "Arun Kumar",
  "email": "arun@example.com",
  "department": "CSE",
  "section": "A"
}
```

### List students
`GET /api/students`

### Submit feedback
`POST /api/feedback`
```json
{
  "studentId": 1,
  "subject": "Data Structures",
  "facultyName": "Dr. Kumar",
  "rating": 5,
  "comments": "Clear explanations and useful examples."
}
```

### List feedback
- `GET /api/feedback`
- `GET /api/feedback/1`
- `GET /api/feedback/student/1`
- `GET /api/feedback/subject/Data%20Structures`

### Delete feedback
`DELETE /api/feedback/1`

## Project structure
```text
src/main/java/com/example/studentfeedback/
  controller/
  model/
  repository/
  service/
  StudentFeedbackApplication.java
src/main/resources/application.properties
```

## Note
This is a clean standalone implementation using a conventional Spring Boot Maven layout. The linked GitHub repository could not be fetched in this session, so this ZIP has not been verified against that repository's exact package names or file structure.
