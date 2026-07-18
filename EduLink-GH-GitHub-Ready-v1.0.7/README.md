# EduLink GH System

EduLink GH is a Java client-server tutoring platform for students, tutors, and administrators.

## Project Structure

```text
Central-Server/EduLink-GH-Central-Server/   Spring Boot backend and server scripts
Client/EduLink-GH-Client-v1.0.7/            JavaFX desktop client
```

## Main Technologies

- Java 21
- JavaFX
- Spring Boot
- MySQL
- Maven
- Gmail SMTP for OTP and notifications

## Main Features

- Student, tutor, and administrator roles
- Tutor discovery and session booking
- OTP verification and password reset
- Simulated Mobile Money payment workflow
- Ratings, feedback, and notifications
- Central backend with shared MySQL database
- Client update workflow

## Important GitHub Safety Notes

This GitHub-ready copy does not include build outputs, database dumps, runtime uploads, logs, real secrets, or private configuration files.

Before running the system, set your own local environment values for:

- `DB_PASSWORD`
- `JWT_SECRET`
- `APP_ADMIN_PASSWORD`
- `APP_DEMO_PASSWORD`
- `SPRING_MAIL_USERNAME`
- `SPRING_MAIL_PASSWORD`

Use `.env.example` only as a guide. Do not commit real passwords.

## Basic Run Guide

### Backend

```bash
cd Central-Server/EduLink-GH-Central-Server/backend
mvn spring-boot:run
```

### Client

```bash
cd Client/EduLink-GH-Client-v1.0.7/app
mvn javafx:run
```

Update `CENTRAL_SERVER_URL.txt` or set `EDULINK_API_BASE_URL` to match your backend server address.
