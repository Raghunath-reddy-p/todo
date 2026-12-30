# ToDo App Backend

A RESTful ToDo application backend built with Java, Spring Boot, Spring Data JPA, Maven, and MySQL.

## Features

- Create todos
- Get all todos
- Get a single todo
- Update todos
- Change completion status
- Delete todos
- User registration, login, and logout

## Technologies

- Java 17
- Spring Boot
- Spring Web
- Spring Data JPA
- Spring Security
- MySQL
- Maven

## Project Structure

```text
src/main/java/com/ToDo/
├── controller/
├── service/
├── repository/
├── ToDo.java
├── User.java
└── ToDoApplication.java

src/main/resources/
└── application.properties
```

## REST API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register user |
| POST | `/api/auth/login` | Login |
| POST | `/api/auth/logout` | Logout |
| GET | `/api/auth/me` | Current user |
| POST | `/api/todos` | Create todo |
| GET | `/api/todos` | Get all todos |
| GET | `/api/todos/{id}` | Get one todo |
| PUT | `/api/todos/{id}` | Update todo |
| PATCH | `/api/todos/{id}/status` | Update status |
| DELETE | `/api/todos/{id}` | Delete todo |

## Requirements

- JDK 17
- Maven
- MySQL Server
- VS Code or IntelliJ IDEA

## How to Run

1. Clone the repository.
2. Open the project in VS Code.
3. Create the MySQL database.
4. Configure the database connection in `application.properties`.
5. Run the application from the terminal.

```powershell
mvn spring-boot:run
```

If Maven Wrapper is available on Windows, use

```powershell
.\mvnw.cmd spring-boot:run
```

The default server address is `http://localhost:8080`.

## API Testing

Use Postman to test the REST endpoints.
