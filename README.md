# 🎫 IT Service Management & Ticketing System

A full-stack web application for managing IT support requests, tracking ticket progress, and controlling access through role-based permissions.

## 📌 Overview

The **IT Service Management & Ticketing System** helps employees raise IT support tickets and enables support agents to manage assigned issues. Administrators can oversee ticket assignments and system access.

The application provides a centralized platform for ticket creation, tracking, resolution, and user management.

## ✨ Features

### 👤 Employee

* Register and log in securely.
* Create IT support tickets.
* View and track personal tickets.
* View ticket details and status.
* Update permitted ticket information.
* Add comments to accessible tickets.
* Manage profile information.

### 🛠️ Support Agent

* Log in with support agent access.
* View assigned tickets.
* Review ticket descriptions and details.
* Update ticket status according to the permitted workflow.
* Resolve assigned issues.
* Add comments to accessible tickets.

### 👑 Administrator

* Access system-wide ticket information.
* Assign tickets to support agents.
* Manage users and role-based access.
* Monitor ticket progress.
* Perform permitted administrative operations.

### 🔐 Authentication & Security

* User registration and login.
* OTP-based verification flow.
* Password reset functionality.
* JWT-based authentication.
* Role-based authorization.
* Protected API endpoints.
* Input validation and error handling.

### 🎫 Ticket Management

* Create and track IT support requests.
* Maintain ticket titles and descriptions.
* Set ticket priorities.
* Track ticket status.
* Assign tickets to support agents.
* Manage ticket comments.
* Control access according to user roles.

## 🔄 Ticket Status Workflow

Tickets follow a status workflow supported by the application:

**OPEN → IN_PROGRESS → RESOLVED → CLOSED**

## 🧑‍💻 Technology Stack

### Frontend

* React.js
* Vite
* JavaScript
* Axios
* React Router
* CSS

### Backend

* Java 21
* Spring Boot
* Spring Web
* Spring Data JPA
* Spring Security
* JWT Authentication
* Bean Validation
* Maven

### Database

* PostgreSQL
* Hibernate ORM

### Development Tools

* Visual Studio Code
* Git and GitHub
* Postman
* npm
* Maven

## 🏗️ System Architecture

The application follows a client-server architecture.

* **Frontend:** Provides the user interface and communicates with backend APIs.
* **Backend:** Handles authentication, business logic, ticket management, and authorization.
* **Database:** Stores user accounts, tickets, assignments, and related application data.

```text
              ┌──────────────────────┐
              │    React Frontend    │
              │   Vite + JavaScript  │
              └──────────┬───────────┘
                         │ HTTP / REST API
                         ▼
              ┌──────────────────────┐
              │  Spring Boot Backend │
              │ Authentication       │
              │ Business Logic       │
              │ Role-Based Access    │
              └──────────┬───────────┘
                         │ JPA / Hibernate
                         ▼
              ┌──────────────────────┐
              │     PostgreSQL       │
              │   Database Storage   │
              └──────────────────────┘
```

## 📁 Project Structure

```text
IT-Service-Management-Ticketing-System/
│
├── backend/
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       └── resources/
│   ├── pom.xml
│   └── .gitignore
│
├── frontend/
│   ├── src/
│   ├── public/
│   ├── package.json
│   └── index.html
│
├── README.md
└── .gitignore
```

## ⚙️ Prerequisites

Install the following before running the project:

* Java Development Kit (JDK) 21
* Maven
* Node.js and npm
* PostgreSQL
* Git

## 🚀 Getting Started

### 1. Clone the Repository

```bash
git clone https://github.com/yaminisiripireddy/IT-Service-Management-Ticketing-System.git
cd IT-Service-Management-Ticketing-System
```

### 2. Configure the Database

Create a PostgreSQL database named:

```sql
CREATE DATABASE it_service_management;
```

Configure the database connection details in the backend environment or application configuration.

Do not commit database passwords, JWT secrets, email credentials, or other sensitive configuration values to GitHub.

### 3. Run the Backend

Open a terminal and navigate to the backend directory:

```bash
cd backend
mvn spring-boot:run
```

The backend is configured to run on:

`http://localhost:8080`

### 4. Run the Frontend

Open another terminal from the project root:

```bash
cd frontend
npm install
npm run dev
```

Open the local URL displayed by Vite in your terminal. The frontend development port may vary depending on the configuration and port availability.

## 🔗 API Integration

The React frontend communicates with the Spring Boot backend through REST APIs.

The backend handles:

* Authentication and account verification.
* Ticket creation and retrieval.
* Ticket status and priority management.
* Ticket assignments.
* User and role management.
* Ticket comments and related operations.

## 🛡️ Security Considerations

* Use JWT authentication for protected operations.
* Enforce authorization on the backend.
* Validate incoming request data.
* Keep sensitive configuration outside version control.
* Use environment variables for secrets and credentials.
* Restrict administrative operations to authorized users.

## 🔮 Future Enhancements

* Email notifications for ticket updates.
* Dashboard analytics and ticket statistics.
* Advanced ticket filtering and search.
* Ticket SLA tracking and escalation.
* Audit logs for administrative actions.
* Improved automated testing.
* Deployment to a production hosting environment.

## 🎯 Project Objective

The objective of this project is to build a practical full-stack IT support platform that demonstrates frontend-backend integration, REST API development, database management, authentication, and role-based access control.

## 👩‍💻 Developer

**Yamini Siripireddy**

* GitHub: [yaminisiripireddy](https://github.com/yaminisiripireddy)
* Portfolio: [Personal Portfolio](https://yaminisiripireddy.github.io/portfolio)
* LinkedIn: [LinkedIn Profile](https://linkedin.com/in/yamini-siripireddy-21394832b/)

---

⭐ If you find this project interesting, consider giving the repository a star.
