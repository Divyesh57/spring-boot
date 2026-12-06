# CRM Application

A beginner-friendly Customer Relationship Management web application built with **Java 17, Spring Boot, Spring MVC, Thymeleaf, Spring Data JPA and MySQL**.

## Features
- Dashboard with lead, contact and task summaries
- Lead management: create, view, edit, delete and update lead status
- Contact management: create, view, edit and delete customer contacts
- Task management: create, view, edit, delete and mark tasks complete
- Search leads by name, email or company
- Responsive sidebar-based UI

## Requirements
- JDK 17+
- Maven 3.8+
- MySQL 8+

## Database setup
Run this in MySQL:
```sql
CREATE DATABASE crm_db;
```
Open `src/main/resources/application.properties` and change the MySQL username/password to match your local installation.

## Run
From the folder containing `pom.xml`:
```bash
mvn clean install
mvn spring-boot:run
```
Open http://localhost:8080

## Demo data
The application inserts a few sample leads, contacts and tasks on first startup when the tables are empty. You can delete or edit them.

## Main routes
- `/` or `/dashboard`
- `/leads`
- `/contacts`
- `/tasks`

> This is a local learning/demo project. Add authentication, role-based permissions, audit logging and production database credentials before deploying it publicly.
