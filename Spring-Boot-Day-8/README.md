# Spring Boot Day 8 – Database Normalization

A Spring Boot REST API demonstrating relational database normalization using four related tables:
`departments`, `students`, `courses`, and `enrollments`.

## Why this is normalized
- Department details are stored once in `departments`; students store only `department_id`.
- Student details are stored once in `students`.
- Course details are stored once in `courses`.
- The many-to-many Student–Course relationship is represented by `enrollments`.
- Primary keys and foreign keys link the tables; a unique constraint prevents the same student being enrolled in the same course twice.
- Columns store single values (1NF); entity facts are separated (2NF/3NF-oriented design).

## Technology
Java 21, Spring Boot 3.4, Spring Web, Spring Data JPA, H2 database.

H2 is embedded and file-backed, so no MySQL installation is required. Data is stored under `./data`.

## Run in VS Code
Open this folder (`Spring-Boot-Day-8`) in VS Code. In its terminal run:

```powershell
java -version
```

Then use the Maven wrapper from your repository root:

```powershell
cd D:\Ioc-Training-main
.\mvnw.cmd -f .\Spring-Boot-Day-8\pom.xml clean spring-boot:run
```

Or, if Maven is installed and you are already inside this folder:

```powershell
mvn spring-boot:run
```

The API runs at `http://localhost:8086`.

H2 console: `http://localhost:8086/h2-console`
- JDBC URL: `jdbc:h2:file:./data/day8db`
- User: `sa`
- Password: leave blank

## Test with PowerShell

Create a department:

```powershell
$dept = @{ name = "Artificial Intelligence" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8086/api/departments" -Method POST -ContentType "application/json" -Body $dept
```

Create a student (use the department id returned above):

```powershell
$student = @{ name = "Arun Kumar"; email = "arun@example.com"; departmentId = 1 } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8086/api/students" -Method POST -ContentType "application/json" -Body $student
```

Create a course:

```powershell
$course = @{ code = "AI101"; title = "Introduction to AI" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8086/api/courses" -Method POST -ContentType "application/json" -Body $course
```

Create an enrollment (use student/course ids returned above):

```powershell
$enrollment = @{ studentId = 1; courseId = 1; grade = "A" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8086/api/enrollments" -Method POST -ContentType "application/json" -Body $enrollment
```

List records:
- `GET http://localhost:8086/api/departments`
- `GET http://localhost:8086/api/students`
- `GET http://localhost:8086/api/courses`
- `GET http://localhost:8086/api/enrollments`

## Generated tables

Hibernate creates the normalized tables from the JPA entities on first run. `spring.jpa.show-sql=true` prints the SQL in the terminal.
