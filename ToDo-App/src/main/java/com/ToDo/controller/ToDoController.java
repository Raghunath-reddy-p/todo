package com.ToDo;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
class ToDoController {

    private final ToDoService toDoService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    ToDoController(
            ToDoService toDoService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository) {
        this.toDoService = toDoService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    // ---------------- AUTHENTICATION ----------------

    @PostMapping("/auth/register")
    ResponseEntity<MessageResponse> register(@Valid @RequestBody RegisterRequest request) {
        toDoService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("Registration successful"));
    }

    @PostMapping("/auth/login")
    ResponseEntity<MessageResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email().trim().toLowerCase(),
                        request.password()
                )
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        return ResponseEntity.ok(new MessageResponse("Login successful"));
    }

    @PostMapping("/auth/logout")
    ResponseEntity<MessageResponse> logout(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) {

        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return ResponseEntity.ok(new MessageResponse("Logout successful"));
    }

    @GetMapping("/auth/me")
    ResponseEntity<Map<String, String>> currentUser(Authentication authentication) {
        return ResponseEntity.ok(Map.of("email", authentication.getName()));
    }

    // ---------------- TO-DO OPERATIONS ----------------

    @PostMapping("/todos")
    ResponseEntity<ToDoResponse> createTask(
            @Valid @RequestBody ToDoRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toDoService.createTask(request, authentication.getName()));
    }

    @GetMapping("/todos")
    ResponseEntity<List<ToDoResponse>> getAllTasks(Authentication authentication) {
        return ResponseEntity.ok(toDoService.getAllTasks(authentication.getName()));
    }

    @GetMapping("/todos/{id}")
    ResponseEntity<ToDoResponse> getTask(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(toDoService.getTask(id, authentication.getName()));
    }

    @PutMapping("/todos/{id}")
    ResponseEntity<ToDoResponse> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody ToDoRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                toDoService.updateTask(id, request, authentication.getName()));
    }

    @PatchMapping("/todos/{id}/status")
    ResponseEntity<ToDoResponse> updateStatus(
            @PathVariable Long id,
            @RequestBody StatusRequest request,
            Authentication authentication) {
        if (request.completed() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "completed is required");
        }
        return ResponseEntity.ok(
                toDoService.updateStatus(id, request.completed(), authentication.getName()));
    }

    @DeleteMapping("/todos/{id}")
    ResponseEntity<Void> deleteTask(
            @PathVariable Long id,
            Authentication authentication) {
        toDoService.deleteTask(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}

// Request and response types are kept in this existing Java file.
record RegisterRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 6, max = 100) String password) {
}

record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password) {
}

record ToDoRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 2000) String description,
        Boolean completed) {
}

record StatusRequest(Boolean completed) {
}

record ToDoResponse(
        Long id,
        String title,
        String description,
        boolean completed,
        LocalDateTime createdAt) {
}

record MessageResponse(String message) {
}

@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<MessageResponse> handleAuthentication(AuthenticationException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new MessageResponse("Invalid email or password"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<MessageResponse> handleResponseStatus(ResponseStatusException exception) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        return ResponseEntity.status(status)
                .body(new MessageResponse(
                        exception.getReason() == null ? "Request failed" : exception.getReason()));
    }
}
