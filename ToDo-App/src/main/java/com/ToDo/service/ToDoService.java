package com.ToDo;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    UserDetailsServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPassword())
                .roles("USER")
                .build();
    }
}

@Service
public class ToDoService {

    private final ToDoRepository toDoRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public ToDoService(
            ToDoRepository toDoRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.toDoRepository = toDoRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = new User(
                request.name().trim(),
                email,
                passwordEncoder.encode(request.password())
        );
        userRepository.save(user);
    }

    @Transactional
    public ToDoResponse createTask(ToDoRequest request, String email) {
        User user = getUser(email);
        boolean completed = Boolean.TRUE.equals(request.completed());

        ToDo task = new ToDo(
                request.title().trim(),
                request.description(),
                completed,
                user
        );

        return toResponse(toDoRepository.save(task));
    }

    @Transactional(readOnly = true)
    public List<ToDoResponse> getAllTasks(String email) {
        User user = getUser(email);
        return toDoRepository.findAllByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ToDoResponse getTask(Long id, String email) {
        User user = getUser(email);
        return toResponse(findTaskForUser(id, user.getId()));
    }

    @Transactional
    public ToDoResponse updateTask(Long id, ToDoRequest request, String email) {
        User user = getUser(email);
        ToDo task = findTaskForUser(id, user.getId());

        task.setTitle(request.title().trim());
        task.setDescription(request.description());

        if (request.completed() != null) {
            task.setCompleted(request.completed());
        }

        return toResponse(toDoRepository.save(task));
    }

    @Transactional
    public ToDoResponse updateStatus(Long id, boolean completed, String email) {
        User user = getUser(email);
        ToDo task = findTaskForUser(id, user.getId());
        task.setCompleted(completed);
        return toResponse(toDoRepository.save(task));
    }

    @Transactional
    public void deleteTask(Long id, String email) {
        User user = getUser(email);
        ToDo task = findTaskForUser(id, user.getId());
        toDoRepository.delete(task);
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));
    }

    private ToDo findTaskForUser(Long id, Long userId) {
        return toDoRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Task not found"));
    }

    private ToDoResponse toResponse(ToDo task) {
        return new ToDoResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.isCompleted(),
                task.getCreatedAt()
        );
    }
}


// Security configuration is kept in this existing service file.
@org.springframework.context.annotation.Configuration
class SecurityConfig {

    private final UserDetailsServiceImpl userDetailsService;

    SecurityConfig(UserDetailsServiceImpl userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    @org.springframework.context.annotation.Bean
    org.springframework.security.crypto.password.PasswordEncoder passwordEncoder() {
        return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
    }

    @org.springframework.context.annotation.Bean
    org.springframework.security.authentication.AuthenticationProvider authenticationProvider(
            org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {

        org.springframework.security.authentication.dao.DaoAuthenticationProvider provider =
                new org.springframework.security.authentication.dao.DaoAuthenticationProvider();

        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @org.springframework.context.annotation.Bean
    org.springframework.security.authentication.AuthenticationManager authenticationManager(
            org.springframework.security.config.annotation.authentication.configuration
                    .AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @org.springframework.context.annotation.Bean
    org.springframework.security.web.context.SecurityContextRepository securityContextRepository() {
        return new org.springframework.security.web.context.HttpSessionSecurityContextRepository();
    }

    @org.springframework.context.annotation.Bean
    org.springframework.security.web.SecurityFilterChain securityFilterChain(
            org.springframework.security.config.annotation.web.builders.HttpSecurity http,
            org.springframework.security.web.context.SecurityContextRepository repository)
            throws Exception {

        http
            // CSRF is disabled for straightforward local Postman API testing.
            // Re-enable and configure CSRF before deploying a cookie/session app.
            .csrf(csrf -> csrf.disable())
            .securityContext(context -> context
                    .securityContextRepository(repository)
                    .requireExplicitSave(true))
            .sessionManagement(session -> session
                    .sessionCreationPolicy(
                            org.springframework.security.config.http.SessionCreationPolicy.IF_REQUIRED))
            .authenticationProvider(authenticationProvider(passwordEncoder()))
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers("/api/auth/register", "/api/auth/login").permitAll()
                    .anyRequest().authenticated());

        return http.build();
    }
}
