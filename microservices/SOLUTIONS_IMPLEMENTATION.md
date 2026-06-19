# 🔧 GUIDE DE CORRECTIONS - IMPLÉMENTATION

Ce document contient les solutions détaillées pour corriger les problèmes identifiés dans la revue de code.

---

## 1. CORRECTION SÉCURITÉ - GATEWAY SECURITY CONFIG

### Avant (❌ Non Sécurisé)
```java
package com.pfe.projet.getaway.Security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .anyExchange().permitAll()
                )
                .build();
    }
}
```

### Après (✅ Sécurisé)
```java
package com.pfe.projet.getaway.Security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.reactive.CorsWebFilter;
import java.util.function.Consumer;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                // CSRF : Safe à désactiver pour API stateless, mais documenter
                .csrf(csrf -> csrf.disable())
                
                // Autorisation basée sur les routes
                .authorizeExchange(exchanges -> exchanges
                        // Routes publiques
                        .pathMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .pathMatchers("/api-docs/**", "/swagger-ui/**", "/swagger-resources/**").permitAll()
                        
                        // Routes protégées
                        .pathMatchers("/api/v1/**").authenticated()
                        
                        // Deny all autres
                        .anyExchange().denyAll()
                )
                
                // OAuth2 Resource Server avec JWT
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwtSpec -> jwtSpec
                                .jwtAuthenticationConverter(new KeycloakJwtAuthenticationConverter())
                        )
                )
                
                // CORS configuration
                .cors(cors -> cors.disable()) // CORS géré par CorsWebFilter
                
                .build();
    }
}
```

---

## 2. CORRECTION - ENCRYPTION DES MOTS DE PASSE

### Créer une configuration de sécurité
```java
package com.pfe.projet.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SecurityBeanConfig {
    
    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt avec strength 12 (plus fort mais plus lent)
        return new BCryptPasswordEncoder(12);
    }
}
```

### Modifier l'entité User
```java
package com.pfe.projet.User;

import jakarta.persistence.*;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@EntityListeners(AuditingEntityListener.class)
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nom;
    private String prenom;

    @Column(unique = true)
    private String email;

    // Le mot de passe est maintenant storé en hash (255 caractères pour BCrypt)
    @Column(length = 255)
    private String motDePasse;

    @Enumerated(EnumType.STRING)
    private Role role;

    private String reunionId;

    @ElementCollection(fetch = FetchType.LAZY)
    private List<Long> notificationIds = new ArrayList<>();
    
    @Column(name = "created_at", updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // Constructors, getters, setters...
}
```

### Modifier UserService
```java
package com.pfe.projet.User;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserService {
    
    private final UserRepository repository;
    private final UserMapper mapper;
    private final reunionclient reunionclient;
    private final PasswordEncoder passwordEncoder;
    private final NotificationClient notificationClient;

    public Long createUser(UserRequest request) {
        log.info("Creating new user with email: {}", request.email());
        
        // Vérifier que l'email n'existe pas
        if (repository.existsByEmail(request.email())) {
            throw new UserAlreadyExistsException("User with email " + request.email() + " already exists");
        }
        
        var user = mapper.toUser(request);
        
        // ✅ Encoder le mot de passe
        user.setMotDePasse(passwordEncoder.encode(request.motDePasse()));
        
        var savedUser = repository.save(user);
        log.info("User created successfully with ID: {}", savedUser.getId());
        
        return savedUser.getId();
    }

    public void updateUser(UserRequest request) {
        log.info("Updating user with ID: {}", request.id());
        
        var user = repository.findById(request.id())
                .orElseThrow(() -> new UserNotFoundException(
                        format("No user found with ID: %s", request.id())
                ));
        
        mergerUser(user, request);
        repository.save(user);
        
        log.info("User updated successfully with ID: {}", request.id());
    }

    private void mergerUser(User user, UserRequest request) {
        if (StringUtils.isNotBlank(request.nom())) {
            user.setNom(request.nom());
        }
        if (StringUtils.isNotBlank(request.prenom())) {
            user.setPrenom(request.prenom());
        }
        if (StringUtils.isNotBlank(request.email())) {
            user.setEmail(request.email());
        }
        // ✅ Encoder le mot de passe si fourni
        if (StringUtils.isNotBlank(request.motDePasse())) {
            user.setMotDePasse(passwordEncoder.encode(request.motDePasse()));
        }
    }
}
```

---

## 3. CORRECTION - EXTERNALISER LES CREDENTIALS

### Créer .env.local (ajouter à .gitignore)
```bash
# Database
MYSQL_ROOT_PASSWORD=your_secure_root_password_here_12345!
MYSQL_DATABASE=users
POSTGRES_USER=postgres
POSTGRES_PASSWORD=your_secure_postgres_password_here_12345!
PGDATA=/var/lib/postgresql/data

# MongoDB
MONGO_INITDB_ROOT_USERNAME=admin
MONGO_INITDB_ROOT_PASSWORD=your_secure_mongo_password_here_12345!

# Keycloak
KEYCLOAK_ADMIN=admin
KEYCLOAK_ADMIN_PASSWORD=your_secure_keycloak_password_here_12345!

# Mail Configuration
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=your_email@gmail.com
MAIL_PASSWORD=your_app_password_here

# Application Configuration
EUREKA_URL=http://localhost:8070/eureka
NOTIFICATION_SERVICE_URL=http://notification-service:8050
REUNION_SERVICE_URL=http://reunion-service:8051
```

### Mettre à jour docker-compose.yml
```yaml
version: '3.8'

services:
  mysql:
    image: mysql:8.0
    container_name: mysql-container
    restart: always
    environment:
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
      MYSQL_DATABASE: ${MYSQL_DATABASE}
    ports:
      - "3307:3306"
    networks:
      - app-network
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      timeout: 20s
      retries: 10

  postgres:
    container_name: ms_pg_sql
    image: postgres:15-alpine
    environment:
      POSTGRES_USER: ${POSTGRES_USER}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}
      POSTGRES_DB: reunion_db
      PGDATA: ${PGDATA}
    volumes:
      - postgres:/var/lib/postgresql/data
    ports:
      - "5432:5432"
    networks:
      - microservices-net
    restart: unless-stopped
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${POSTGRES_USER}"]
      interval: 10s
      timeout: 5s
      retries: 5

  keycloak:
    container_name: keycloak-ms
    image: quay.io/keycloak/keycloak:24.0.2
    ports:
      - "9098:8080"
    environment:
      KEYCLOAK_ADMIN: ${KEYCLOAK_ADMIN}
      KEYCLOAK_ADMIN_PASSWORD: ${KEYCLOAK_ADMIN_PASSWORD}
    networks:
      - microservices-net
    command:
      - start-dev

  mongodb:
    container_name: ms_mongo_db
    image: mongo:7-alpine
    ports:
      - "27017:27017"
    volumes:
      - mongo:/data/db
    environment:
      MONGO_INITDB_ROOT_USERNAME: ${MONGO_INITDB_ROOT_USERNAME}
      MONGO_INITDB_ROOT_PASSWORD: ${MONGO_INITDB_ROOT_PASSWORD}
    networks:
      - microservices-net
    healthcheck:
      test: echo 'db.runCommand("ping").ok' | mongosh localhost:27017/test --quiet
      interval: 10s
      timeout: 5s
      retries: 5

networks:
  app-network:
    driver: bridge
  microservices-net:
    driver: bridge

volumes:
  postgres:
  mongo:
```

### Mettre à jour .gitignore
```bash
# Environment variables
.env
.env.local
.env.*.local

# IDE
.vscode/
.idea/
*.swp
*.swo

# Build
target/
build/
dist/

# Logs
*.log
logs/

# Docker
docker-compose.override.yml
```

---

## 4. CORRECTION - VALIDATION DES DTOs

### UserRequest avec validation
```java
package com.pfe.projet.User;

import jakarta.validation.constraints.*;

public record UserRequest(
    @NotNull(message = "ID cannot be null")
    Long id,
    
    @NotBlank(message = "First name cannot be blank")
    @Size(min = 2, max = 50, message = "First name must be between 2 and 50 characters")
    String nom,
    
    @NotBlank(message = "Last name cannot be blank")
    @Size(min = 2, max = 50, message = "Last name must be between 2 and 50 characters")
    String prenom,
    
    @NotBlank(message = "Email cannot be blank")
    @Email(message = "Email should be valid")
    String email,
    
    @NotBlank(message = "Password cannot be blank")
    @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
        message = "Password must contain uppercase, lowercase, numbers and special characters"
    )
    String motDePasse,
    
    @NotNull(message = "Role cannot be null")
    Role role
) {}
```

### Ajouter la validation au Controller
```java
package com.pfe.projet.User;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/v1/Users")
@Validated
public class UserController {
    
    private final UserService service;

    @PostMapping
    public ResponseEntity<Long> createUser(@RequestBody @Valid UserRequest request) {
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(service.createUser(request));
    }

    @PutMapping
    public ResponseEntity<Void> updateUser(@RequestBody @Valid UserRequest request) {
        service.updateUser(request);
        return ResponseEntity.accepted().build();
    }
}
```

---

## 5. CORRECTION - ERROR HANDLING COHÉRENT

### ErrorResponse DTO
```java
package com.pfe.projet.handler;

import java.time.LocalDateTime;
import java.util.Map;

public record ErrorResponse(
    String code,
    String message,
    Map<String, Object> details,
    LocalDateTime timestamp,
    String path
) {
    public ErrorResponse(String code, String message, Map<String, Object> details) {
        this(code, message, details, LocalDateTime.now(), null);
    }
}
```

### GlobalExceptionHandler Unifié
```java
package com.pfe.projet.handler;

import com.pfe.projet.exception.UserNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.dao.DataAccessException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound(
            UserNotFoundException ex, WebRequest request) {
        log.warn("User not found: {}", ex.getMessage());
        
        ErrorResponse response = new ErrorResponse(
            "USER_NOT_FOUND",
            ex.getMessage(),
            null,
            java.time.LocalDateTime.now(),
            request.getDescription(false).replace("uri=", "")
        );
        
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationExceptions(
            MethodArgumentNotValidException ex, WebRequest request) {
        
        Map<String, Object> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        
        log.warn("Validation error: {}", errors);
        
        ErrorResponse response = new ErrorResponse(
            "VALIDATION_ERROR",
            "Validation failed",
            errors,
            java.time.LocalDateTime.now(),
            request.getDescription(false).replace("uri=", "")
        );
        
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(response);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> handleDataAccessException(
            DataAccessException ex, WebRequest request) {
        
        log.error("Database error occurred: ", ex);
        
        ErrorResponse response = new ErrorResponse(
            "DATABASE_ERROR",
            "An error occurred while accessing the database",
            null,
            java.time.LocalDateTime.now(),
            request.getDescription(false).replace("uri=", "")
        );
        
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGlobalException(
            Exception ex, WebRequest request) {
        
        log.error("Unexpected error occurred: ", ex);
        
        ErrorResponse response = new ErrorResponse(
            "INTERNAL_ERROR",
            "An unexpected error occurred. Please try again later.",
            null,
            java.time.LocalDateTime.now(),
            request.getDescription(false).replace("uri=", "")
        );
        
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(response);
    }
}
```

---

## 6. CORRECTION - REFACTORING CODE DUPLIQUÉ

### Créer une classe Utility
```java
package com.pfe.projet.User.util;

import com.pfe.projet.reunion.ReunionResponse;
import com.pfe.projet.reunion.reunionclient;
import io.micrometer.common.util.StringUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class ReunionResolver {
    
    private final reunionclient reunionClient;
    
    private static final String DEFAULT_REUNION_ID = "DEFAULT_REUNION_ID";
    private static final String NULL_STRING = "NULL";

    public ReunionResponse resolveReunion(String reunionId) {
        if (isValidReunionId(reunionId)) {
            return reunionClient.findReunionById(reunionId)
                .orElseGet(this::getDefaultReunion);
        }
        return getDefaultReunion();
    }

    private boolean isValidReunionId(String reunionId) {
        return StringUtils.isNotBlank(reunionId)
            && !reunionId.equals(DEFAULT_REUNION_ID)
            && !reunionId.equals(NULL_STRING);
    }

    private ReunionResponse getDefaultReunion() {
        return new ReunionResponse(
            "Aucune réunion assignée",
            "Aucune réunion assignée",
            "",
            null,
            "",
            ""
        );
    }
}
```

### Utiliser dans UserService
```java
package com.pfe.projet.User;

import com.pfe.projet.User.util.ReunionResolver;
import com.pfe.projet.reunion.ReunionResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserService {
    
    private final UserRepository repository;
    private final UserMapper mapper;
    private final ReunionResolver reunionResolver;
    private final PasswordEncoder passwordEncoder;

    public List<UserResponse> findAllUsers() {
        return repository.findAll()
            .stream()
            .map(this::mapUserToResponse)
            .collect(Collectors.toList());
    }

    public UserResponse findById(Long userId) {
        var user = repository.findById(userId)
            .orElseThrow(() -> new UserNotFoundException(
                format("No user found with ID: %s", userId)
            ));
        
        return mapUserToResponse(user);
    }

    private UserResponse mapUserToResponse(User user) {
        ReunionResponse reunion = reunionResolver.resolveReunion(user.getReunionId());
        
        return new UserResponse(
            user.getId(),
            user.getNom(),
            user.getPrenom(),
            user.getEmail(),
            user.getMotDePasse(),
            user.getRole().toString(),
            user.getReunionId(),
            reunion
        );
    }

    public List<UserResponse> findParticipantsByReunionId(String reunionId) {
        List<User> users = repository.findByReunionId(reunionId);
        
        ReunionResponse reunion = reunionResolver.resolveReunion(reunionId);

        return users.stream()
            .map(user -> new UserResponse(
                user.getId(),
                user.getNom(),
                user.getPrenom(),
                user.getEmail(),
                user.getMotDePasse(),
                user.getRole().toString(),
                user.getReunionId(),
                reunion
            ))
            .collect(Collectors.toList());
    }
}
```

---

## 7. CORRECTION - KAFKA AVEC DEAD LETTER TOPIC

### Configuration Kafka
```java
package com.pfe.projet.notifications.config;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@EnableKafka
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Bean
    public ProducerFactory<String, String> producerFactory() {
        var configProps = new HashMap<String, Object>();
        configProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        configProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configProps.put(ProducerConfig.ACKS_CONFIG, "all");
        configProps.put(ProducerConfig.RETRIES_CONFIG, 3);
        configProps.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, "snappy");

        return new DefaultKafkaProducerFactory<>(configProps);
    }

    @Bean
    public KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public ConsumerFactory<String, String> consumerFactory() {
        var configProps = new HashMap<String, Object>();
        configProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        configProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configProps.put(ConsumerConfig.GROUP_ID_CONFIG, "notification-group");
        configProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        configProps.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        configProps.put(ConsumerConfig.SESSION_TIMEOUT_MS_CONFIG, 30000);
        configProps.put(JsonDeserializer.TRUSTED_PACKAGES, "*");

        return new DefaultKafkaConsumerFactory<>(configProps);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory,
            KafkaTemplate<String, String> kafkaTemplate) {
        
        ConcurrentKafkaListenerContainerFactory<String, String> factory = 
            new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        
        // Configurer le gestionnaire d'erreurs avec DLT
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(
            new DeadLetterPublishingRecoverer(kafkaTemplate),
            new FixedBackOff(1000, 3) // Retry 3 fois avec 1s d'intervalle
        );
        
        // Ajouter les exceptions à ne pas retry
        errorHandler.addNotRetryableExceptions(IllegalArgumentException.class);
        
        factory.setErrorHandler(errorHandler);
        factory.setConcurrency(3);
        
        return factory;
    }
}
```

### Service Kafka Amélioré
```java
package com.pfe.projet.notifications;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.replication.event.ConsumerRecord;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class KafkaConsumerService {

    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final UserClient userClient;
    private final ObjectMapper objectMapper;

    @KafkaListener(
        topics = "reunion-notification-topic",
        groupId = "notification-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void listenToReunionNotification(String message) throws JsonProcessingException {
        log.info("Received message from reunion-notification-topic");
        log.debug("Raw message: {}", message);

        try {
            if (message == null || message.trim().isEmpty()) {
                throw new IllegalArgumentException("Empty message received");
            }

            ReunionNotificationDTO dto = objectMapper.readValue(message, ReunionNotificationDTO.class);
            
            log.info("Processing notification for user: {}", dto.getUserId());
            processNotification(dto);
            
        } catch (JsonProcessingException e) {
            log.error("Failed to parse JSON message: {}", message, e);
            throw new KafkaException("JSON parsing failed", e);
        } catch (Exception e) {
            log.error("Unexpected error processing notification", e);
            throw new KafkaException("Processing failed", e);
        }
    }

    @KafkaListener(
        topics = "reunion-notification-topic.DLT",
        groupId = "notification-group"
    )
    public void handleDltMessage(ConsumerRecord<String, String> record) {
        log.error("Message moved to Dead Letter Topic - " +
            "Topic: {}, Partition: {}, Offset: {}, Key: {}, Value: {}",
            record.getTopic(), record.getPartition(), record.getOffset(),
            record.key(), record.value());
        
        // Enregistrer en base pour analyse manuelle
        // TODO: Implémenter la logique de tracking des messages en DLT
    }

    private void processNotification(ReunionNotificationDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new IllegalArgumentException("Invalid DTO: userId is required");
        }

        String notificationText;
        String emailSubject;
        String emailBody;

        if ("CREATION".equalsIgnoreCase(dto.getType())) {
            notificationText = buildCreationNotification(dto);
            emailSubject = "Nouvelle réunion créée : " + dto.getTitre();
            emailBody = buildCreationEmailBody(dto);
            
        } else if ("UPDATE".equalsIgnoreCase(dto.getType())) {
            notificationText = buildUpdateNotification(dto);
            emailSubject = "Action requise : " + dto.getTitre();
            emailBody = buildUpdateEmailBody(dto);
            
        } else {
            throw new IllegalArgumentException("Unknown notification type: " + dto.getType());
        }

        // Sauvegarder la notification
        Notification notification = new Notification(dto.getUserId(), notificationText);
        notificationRepository.save(notification);
        log.info("Notification saved for user ID: {}", dto.getUserId());

        // Envoyer l'email
        try {
            String email = userClient.getUserEmail(dto.getUserId());
            if (email != null) {
                emailService.sendEmail(email, emailSubject, emailBody);
                log.info("Email sent to: {}", email);
            }
        } catch (Exception e) {
            log.warn("Failed to send email to user {}: {}", dto.getUserId(), e.getMessage());
            // Ne pas échouer si l'email échoue
        }
    }

    private String buildCreationNotification(ReunionNotificationDTO dto) {
        return String.format(
            "Une nouvelle réunion a été créée : %s (ID: %s) : %s, Lieu : %s, Date : %s, Heure : %s, Description : %s",
            dto.getUserNom(), dto.getUserId(), dto.getTitre(),
            dto.getLieu(), dto.getDate(), dto.getHeure(), dto.getDescription()
        );
    }

    private String buildUpdateNotification(ReunionNotificationDTO dto) {
        return String.format(
            "Vous êtes désigné(e) responsable d'une action dans la réunion \"%s\"\n\n" +
            "Date de l'action : %s\n" +
            "Merci de vous assurer de la bonne réalisation de cette tâche.",
            dto.getTitre(), dto.getDateAction()
        );
    }

    private String buildCreationEmailBody(ReunionNotificationDTO dto) {
        return String.format(
            "Objet : Réunion d'équipe – [%s]\n\n" +
            "Chers collègues,\n\n" +
            "Je vous informe qu'une réunion aura lieu le %s à %s dans %s pour discuter des points suivants :\n%s\n\n" +
            "Merci de confirmer votre présence.\n\n" +
            "Cordialement,\nZeyneb Rezgui\nResponsable RH – GPro Consulting",
            dto.getTitre(), dto.getDate(), dto.getHeure(), dto.getLieu(), dto.getDescription()
        );
    }

    private String buildUpdateEmailBody(ReunionNotificationDTO dto) {
        return String.format(
            "Objet : Action requise – [%s]\n\n" +
            "Chers collègues,\n\n" +
            "Vous êtes désigné(e) responsable d'une action dans la réunion \"%s\".\n" +
            "Date de l'action : %s\n\n" +
            "Description de l'action :\n%s\n\n" +
            "Merci de vous assurer de la bonne réalisation de cette tâche.\n\n" +
            "Cordialement,\nZeyneb Rezgui\nResponsable RH – GPro Consulting",
            dto.getTitre(), dto.getTitre(), dto.getDateAction(), dto.getDescriptionAction()
        );
    }
}
```

---

## 8. CORRECTION - COMMUNICATION ENTRE SERVICES

### Configuration RestTemplate avec Timeout
```java
package com.pfe.projet.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
            .setConnectTimeout(Duration.ofSeconds(10))
            .setReadTimeout(Duration.ofSeconds(10))
            .requestFactory(this::clientHttpRequestFactory)
            .build();
    }

    private ClientHttpRequestFactory clientHttpRequestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10000);
        factory.setReadTimeout(10000);
        return new BufferingClientHttpRequestFactory(factory);
    }
}
```

### UserController Amélioré
```java
package com.pfe.projet.User;

import com.pfe.projet.exception.UserNotFoundException;
import com.pfe.projet.notifications.NotificationResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("api/v1/Users")
@Slf4j
public class UserController {

    @Value("${service.notifications.url:http://notification-service:8050}")
    private String notificationServiceUrl;

    private final UserService service;
    private final RestTemplate restTemplate;

    public UserController(UserService service, RestTemplate restTemplate) {
        this.service = service;
        this.restTemplate = restTemplate;
    }

    @GetMapping("/{userId}/notifications")
    public ResponseEntity<List<NotificationResponse>> getUserNotifications(@PathVariable Long userId) {
        log.info("Fetching notifications for user: {}", userId);
        
        try {
            // Vérifier que l'utilisateur existe
            if (!service.existsById(userId)) {
                log.warn("User not found: {}", userId);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            }

            String url = notificationServiceUrl + "/api/v1/Notifications/user/" + userId;
            ResponseEntity<NotificationResponse[]> response = restTemplate
                .getForEntity(url, NotificationResponse[].class);

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                log.info("No notifications found for user: {}", userId);
                return ResponseEntity.ok(new ArrayList<>());
            }

            List<NotificationResponse> notifications = Arrays.asList(response.getBody());
            log.info("Retrieved {} notifications for user: {}", notifications.size(), userId);
            
            return ResponseEntity.ok(notifications);
            
        } catch (RestClientException e) {
            log.error("Error fetching notifications from service for user: {}", userId, e);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ArrayList<>());
        } catch (Exception e) {
            log.error("Unexpected error fetching notifications for user: {}", userId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ArrayList<>());
        }
    }
}
```

---

## 9. CREATION DOCKERFILE POUR CHAQUE SERVICE

### Gateway Service Dockerfile
```dockerfile
# services/getaway/Dockerfile
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app
COPY pom.xml .
COPY .mvn .mvn
RUN ./mvn/maven-wrapper.sh dependency:resolve

COPY src src
RUN ./mvn/maven-wrapper.sh clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/target/getaway-*.jar getaway.jar

ENV JAVA_OPTS="-Xmx512m -Xms256m"
EXPOSE 8222

HEALTHCHECK --interval=30s --timeout=10s --start-period=5s --retries=3 \
    CMD wget --quiet --tries=1 --spider http://localhost:8222/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "${JAVA_OPTS}", "getaway.jar"]
```

### Users Service Dockerfile
```dockerfile
# services/USERS/Dockerfile
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app
COPY pom.xml .
COPY .mvn .mvn
RUN ./mvn/maven-wrapper.sh dependency:resolve

COPY src src
RUN ./mvn/maven-wrapper.sh clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/target/USERS-*.jar users-service.jar

ENV JAVA_OPTS="-Xmx512m -Xms256m"
EXPOSE 8090

HEALTHCHECK --interval=30s --timeout=10s --start-period=5s --retries=3 \
    CMD wget --quiet --tries=1 --spider http://localhost:8090/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "${JAVA_OPTS}", "users-service.jar"]
```

---

## 10. CONFIGURATION APPLICATION.YML AMÉLIORÉE

### USERS Service - application.yml
```yaml
spring:
  application:
    name: users-service
  
  datasource:
    url: jdbc:mysql://${MYSQL_HOST:localhost}:${MYSQL_PORT:3307}/users?serverTimezone=UTC&createDatabaseIfNotExist=true&useSSL=false
    username: ${MYSQL_USER:root}
    password: ${MYSQL_PASSWORD:root_password}
    driver-class-name: com.mysql.cj.jdbc.Driver
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
      idle-timeout: 600000
      auto-commit: true
      max-lifetime: 1800000
      leak-detection-threshold: 60000

  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQL8Dialect
        format_sql: true
        use_sql_comments: true

  mail:
    host: ${MAIL_HOST:localhost}
    port: ${MAIL_PORT:1025}
    username: ${MAIL_USERNAME:}
    password: ${MAIL_PASSWORD:}

  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
    consumer:
      group-id: users-group
      auto-offset-reset: earliest

  cloud:
    config:
      enabled: false

  jackson:
    serialization:
      fail-on-empty-beans: false

eureka:
  instance:
    lease-renewal-interval-in-seconds: 10
    lease-expiration-duration-in-seconds: 30
    prefer-ip-address: true
  client:
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8070/eureka/}

server:
  port: ${SERVER_PORT:8090}
  servlet:
    context-path: /

management:
  endpoints:
    web:
      exposure:
        include: health,metrics,prometheus,info
  endpoint:
    health:
      show-details: when-authorized
  tracing:
    sampling:
      probability: 1.0

logging:
  level:
    root: INFO
    com.pfe.projet: DEBUG
  pattern:
    console: "%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n"
```

---

Continuez à suivre ce guide pour l'implémentation progressive des corrections!
