EDULINK GH — FULL SOURCE CODE PACKAGE
=====================================

This package contains the complete source code for the EduLink GH application.

PROJECT PARTS
-------------

1. EduLink GH Client
   Location:
   Client/EduLink-GH-Client-v1.0.7

   Main technology:
   JavaFX desktop application

   Important folders/files:
   - app/src/main/java/com/edulinkgh
   - app/src/main/resources
   - app/pom.xml
   - START_EDULINK.cmd
   - RECOVER_AND_START.cmd

   This is the app used by students, tutors and administrators.


2. EduLink GH Central Server
   Location:
   Central-Server/EduLink-GH-Central-Server

   Main technology:
   Spring Boot REST API with MySQL

   Important folders/files:
   - backend/src/main/java/com/edulinkgh
   - backend/src/main/resources
   - backend/pom.xml
   - SETUP_EDULINK_CENTRAL_SERVER.cmd
   - UPDATE_EXISTING_SERVER.cmd
   - CONFIGURE_OTP_EMAIL.cmd
   - PUBLISH_CLIENT_UPDATE.cmd

   This handles authentication, OTP, users, sessions, payments, updates and database communication.


HOW TO SUBMIT
-------------

For source-code submission, submit this full ZIP package.

If your lecturer wants separate folders, extract this ZIP and submit:

- Client/EduLink-GH-Client-v1.0.7
- Central-Server/EduLink-GH-Central-Server


NOTES
-----

- The client ZIP alone is not the full application source code.
- The server ZIP is also required because the app depends on the central Spring Boot backend.
- The database itself is not source code. It is created and managed by the server setup scripts.
- Do not submit only START_EDULINK.cmd; it is just the launcher.
- The actual Java source code is inside the src/main/java folders.
