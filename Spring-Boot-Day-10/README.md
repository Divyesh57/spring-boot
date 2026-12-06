# Day 10 – Spring Boot CRUD Practice
The linked GitHub Day 6 page could not be opened by the browsing tool, so its exact contents could not be verified. This is an independent Spring Boot practice folder using a conventional Maven layout, not a copy of that repository.

## Topics
Spring Boot entry point, REST controller, GET/POST/PUT/DELETE, JPA entity, JpaRepository, request validation, H2 database.

## Run from D:\Ioc-Training-main
```powershell
& ".\mvnw.cmd" -f ".\Day-10-Spring-Boot-Practice\pom.xml" spring-boot:run
```
App: http://localhost:8087 | H2: http://localhost:8087/h2-console
JDBC URL: `jdbc:h2:file:./data/day10db`, user `sa`, blank password.

## API
- POST `/api/books` body: `{"title":"Clean Code","author":"Robert C. Martin","isbn":"ISBN-001"}`
- GET `/api/books`
- GET `/api/books/{id}`
- PUT `/api/books/{id}` with the same JSON body
- DELETE `/api/books/{id}`

PowerShell POST:
```powershell
$b = @{title="Clean Code";author="Robert C. Martin";isbn="ISBN-001"} | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8087/api/books" -Method POST -ContentType "application/json" -Body $b
```
