EDULINK GH — CENTRAL SERVER

Version: 1

UPDATE AN EXISTING SERVER
Run UPDATE_EXISTING_SERVER.cmd as Administrator. The update preserves the MySQL database, uploaded files and protected email configuration.

NEW INSTALLATION
Run SETUP_EDULINK_CENTRAL_SERVER.cmd as Administrator.

EMAIL CONFIGURATION
Run CONFIGURE_OTP_EMAIL.cmd to configure the SMTP account used for registration, password, sign-in and two-factor security codes.

OPERATIONS
- CHECK_EDULINK_SERVER.cmd checks the service.
- CHECK_EMAIL_STATUS.cmd checks email configuration and recent delivery results.
- START_EDULINK_SERVER.cmd starts the service.
- STOP_EDULINK_SERVER.cmd stops the service.

The central service is written in Java using Spring Boot and uses MySQL for live shared data.

Security email delivery includes one automatic retry for temporary SMTP failures.
