# Student Feedback System

A beginner-friendly Spring Boot + MySQL web application for collecting and managing student feedback about courses and faculty members.

This project follows the same general stack and MVC/JPA approach as the StudentHub application in the reference repository: Java 17, Spring Boot 3.4.5, Spring MVC, Thymeleaf, Spring Data JPA/Hibernate, MySQL, Maven and Bean Validation.

## Features

- Student feedback submission form
- Student, department, course and faculty details
- Ratings for teaching quality, course content, communication and overall experience (1–5)
- Server-side validation for required fields, email format, text lengths and rating ranges
- Dashboard with total submissions and average overall rating
- Browse, search and filter feedback records
- View complete feedback details
- Edit and delete feedback records
- Responsive pages for desktop and mobile
- Automatic creation/update of the `feedback` table through Hibernate

## Technology stack

- Java 17
- Spring Boot 3.4.5
- Spring MVC (Spring Web)
- Thymeleaf
- Spring Data JPA / Hibernate
- MySQL 8+
- Maven
- HTML and CSS

## Requirements

1. JDK 17 or later
2. MySQL Server 8 or later
3. Maven 3.6 or later
4. An IDE such as VS Code, IntelliJ IDEA or Spring Tool Suite (optional)

## Setup and run

### 1. Create the MySQL database (optional)

Open MySQL Workbench and run:

```sql
CREATE DATABASE student_feedback;
```

The JDBC URL also includes `createDatabaseIfNotExist=true`, so the database can be created automatically when the configured MySQL user has permission.

### 2. Configure database credentials

Open:

`src/main/resources/application.properties`

The defaults are:

```properties
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:}
```

For a local installation, you can replace the empty default password with your MySQL password. A safer option is to set environment variables before starting the application:

**Windows PowerShell**

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
```

**Linux / macOS**

```bash
export DB_USERNAME=root
export DB_PASSWORD='your_mysql_password'
```

Do not commit real passwords to GitHub.

### 3. Open the project

Extract the ZIP file. Open the `student-feedback-system` folder in VS Code or your preferred Java IDE. Make sure the IDE has selected JDK 17 or later.

### 4. Run with Maven

Open a terminal in the folder containing `pom.xml` and run:

```bash
mvn clean spring-boot:run
```

The first run may take a few minutes while Maven downloads dependencies.

To create an executable JAR instead:

```bash
mvn clean package
java -jar target/student-feedback-1.0.0.jar
```

### 5. Open the application

Visit:

`http://localhost:8080`

Use **Give feedback** to submit a response, **Feedback records** to search submissions, and the dashboard to see the total number of submissions and average rating.

## Main project structure

```text
student-feedback-system/
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/example/studentfeedback/
    │   │   ├── StudentFeedbackApplication.java
    │   │   ├── controller/
    │   │   │   ├── DashboardController.java
    │   │   │   └── FeedbackController.java
    │   │   ├── entity/
    │   │   │   └── Feedback.java
    │   │   ├── repository/
    │   │   │   └── FeedbackRepository.java
    │   │   └── service/
    │   │       └── FeedbackService.java
    │   └── resources/
    │       ├── application.properties
    │       ├── static/css/style.css
    │       └── templates/
    │           ├── fragments.html
    │           ├── index.html
    │           ├── feedback-form.html
    │           ├── feedback-list.html
    │           └── feedback-detail.html
    └── test/java/
```

## Database table

Hibernate creates the `feedback` table. Main columns include:

| Column | Description |
|---|---|
| id | Auto-generated primary key |
| student_name, student_email | Student details |
| department, semester | Academic details |
| course_code, course_name | Course details |
| faculty_name | Faculty being reviewed |
| teaching_quality | Teaching rating from 1 to 5 |
| course_content | Course content rating from 1 to 5 |
| communication | Communication rating from 1 to 5 |
| overall_rating | Overall rating from 1 to 5 |
| comments | Optional written feedback |
| submitted_at | Submission date and time |

## Application routes

| Route | Purpose |
|---|---|
| `GET /` | Dashboard and summary |
| `GET /feedback` | Browse, search and filter feedback |
| `GET /feedback/new` | Open feedback form |
| `POST /feedback` | Save a new feedback submission |
| `GET /feedback/{id}` | View feedback details |
| `GET /feedback/{id}/edit` | Edit a feedback record |
| `POST /feedback/{id}` | Update a feedback record |
| `POST /feedback/{id}/delete` | Delete a feedback record |

## Troubleshooting

- **Access denied for user:** Check `DB_USERNAME` and `DB_PASSWORD`.
- **Communications link failure:** Make sure the MySQL service is running and port `3306` is available.
- **Unknown database:** Create `student_feedback` in MySQL Workbench or confirm that the configured MySQL user can create databases.
- **Port 8080 already in use:** Set `server.port=8081` in `application.properties`, or set the `PORT` environment variable.
- **Maven command not found:** Install Maven and add its `bin` directory to your system PATH, then reopen the terminal.

## Important note before real-world deployment

This is an academic starter project. It does not include user login, role-based access control, or anonymous feedback. The feedback listing, edit and delete pages are not protected by authentication. Do not deploy it with real student information or expose it to the public internet until authentication, authorization, privacy notices, data-retention rules and secure production database settings have been implemented.
