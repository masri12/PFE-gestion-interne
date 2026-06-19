# 📋 REVUE DE CODE - PROJET MICROSERVICES

**Date**: 25 Avril 2026  
**Architecture**: Microservices Spring Boot (Java 17)  
**Environnement**: Docker Compose avec MySQL, PostgreSQL, MongoDB, Kafka, Keycloak, Zipkin

---

## ⚠️ PROBLÈMES CRITIQUES

### 1. **Sécurité - Gateway : CSRF Désactivé et Authentification Permissive**
📍 **Fichier**: [services/getaway/src/main/java/com/pfe/projet/getaway/Security/SecurityConfig.java](services/getaway/src/main/java/com/pfe/projet/getaway/Security/SecurityConfig.java)

```java
@Bean
public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
    return http
        .csrf(ServerHttpSecurity.CsrfSpec::disable)  // ❌ CSRF DÉSACTIVÉ
        .authorizeExchange(exchange -> exchange
            .anyExchange().permitAll()  // ❌ TOUTES LES REQUÊTES AUTORISÉES
        )
        .build();
}
```

**Problèmes**:
- ✗ CSRF désactivé = vulnérable aux attaques Cross-Site Request Forgery
- ✗ `permitAll()` = pas d'authentification requise
- ✗ OAuth2 configuré dans application.yml mais pas utilisé effectivement

**Solution recommandée**:
```java
@Bean
public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
    return http
        .csrf(csrf -> csrf.disable()) // OK pour API REST sans sessions
        .authorizeExchange(exchange -> exchange
            .pathMatchers("/api/v1/**").authenticated()  // Protéger les endpoints
            .pathMatchers("/health", "/metrics").permitAll()
            .anyExchange().denyAll()
        )
        .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
        .build();
}
```

---

### 2. **Mot de Passe Stocké en Clair dans les Variables d'Environnement**
📍 **Fichier**: [docker-compose.yml](docker-compose.yml)

```yaml
environment:
  MYSQL_ROOT_PASSWORD: root_password  # ❌ En clair
  KEYCLOAK_ADMIN_PASSWORD: admin      # ❌ En clair
  POSTGRES_PASSWORD: fatma            # ❌ En clair
  MONGO_INITDB_ROOT_PASSWORD: fatma   # ❌ En clair
```

**Problèmes**:
- ✗ Credentials en dur dans le fichier source
- ✗ Accessible à tous les développeurs
- ✗ Risque de commit accidentel sur Git

**Solution recommandée**:
```bash
# Créer un fichier .env.local (ajouter à .gitignore)
MYSQL_ROOT_PASSWORD=${SECRET_MYSQL_PASSWORD}
KEYCLOAK_ADMIN_PASSWORD=${SECRET_KEYCLOAK_PASSWORD}

# Utiliser dans docker-compose.yml
environment:
  MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
  KEYCLOAK_ADMIN_PASSWORD: ${KEYCLOAK_ADMIN_PASSWORD}
```

---

### 3. **Mot de Passe non Chiffré en Base de Données**
📍 **Fichier**: [services/USERS/src/main/java/com/pfe/projet/User/User.java](services/USERS/src/main/java/com/pfe/projet/User/User.java)

```java
@Entity
public class User {
    private String motDePasse;  // ❌ Stocké en clair
}
```

**Problèmes**:
- ✗ Mots de passe lisibles en base de données
- ✗ Violation des bonnes pratiques de sécurité
- ✗ Risque majeur en cas de brèche

**Solution recommandée**:
```java
@Entity
public class User {
    @Column(length = 255)
    private String motDePasse;  // Stocké comme hash
    
    // En service, utiliser BCrypt ou Argon2
    passwordEncoder.encode(rawPassword);
}

// Dans SecurityConfig
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```

---

## 🔴 PROBLÈMES MAJEURS

### 4. **Requête HTTP Non Sécurisée dans le Controller**
📍 **Fichier**: [services/USERS/src/main/java/com/pfe/projet/User/UserController.java](services/USERS/src/main/java/com/pfe/projet/User/UserController.java)

```java
@GetMapping("/{userId}/notifications")
public ResponseEntity<List<NotificationResponse>> getUserNotifications(@PathVariable Long userId) {
    String notificationServiceUrl = "http://localhost:8050/api/v1/Notifications/user/" + userId; // ❌ HTTP
    ResponseEntity<NotificationResponse[]> response = restTemplate.getForEntity(notificationServiceUrl, 
                                                                                  NotificationResponse[].class);
}
```

**Problèmes**:
- ✗ Hardcodé en dur dans le code
- ✗ HTTP au lieu de HTTPS
- ✗ Pas de gestion d'erreur appropriée
- ✗ Pas de timeout configuré
- ✗ Pas de retry logic

**Solution recommandée**:
```java
@Value("${service.notifications.url:http://notification-service:8050}")
private String notificationServiceUrl;

@GetMapping("/{userId}/notifications")
public ResponseEntity<List<NotificationResponse>> getUserNotifications(@PathVariable Long userId) {
    try {
        String url = notificationServiceUrl + "/api/v1/Notifications/user/" + userId;
        ResponseEntity<NotificationResponse[]> response = restTemplate
            .getForEntity(url, NotificationResponse[].class);
        
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            return ResponseEntity.ok(new ArrayList<>());
        }
        
        return ResponseEntity.ok(Arrays.asList(response.getBody()));
    } catch (RestClientException e) {
        log.error("Error fetching notifications for user {}", userId, e);
        return ResponseEntity.ok(new ArrayList<>());
    }
}
```

---

### 5. **Gestion d'Erreur Incohérente et Incomplète**
📍 **Fichier**: [services/Interventions/src/main/java/com/pfe/projet/handler/GlobalExceptionHandler.java](services/Interventions/src/main/java/com/pfe/projet/handler/GlobalExceptionHandler.java)

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(InterventionNotFoundException.class)
    public ResponseEntity<String> handle(InterventionNotFoundException exp){
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(exp.getMsg());  // ❌ Retourne juste un string
    }
}
```

**Problèmes**:
- ✗ Retourne un string au lieu d'un objet structuré
- ✗ Incohérent avec le GlobalExceptionHandler (qui retourne ErrorResponse)
- ✗ Pas de gestion des NullPointerException
- ✗ Pas de logging
- ✗ Pas de gestion des exceptions de base de données

**Solution recommandée**:
```java
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    
    @ExceptionHandler(InterventionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handle(InterventionNotFoundException exp) {
        log.warn("Resource not found: {}", exp.getMessage());
        return ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(new ErrorResponse("NOT_FOUND", exp.getMessage(), null));
    }
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handle(MethodArgumentNotValidException exp) {
        var errors = new HashMap<String, String>();
        exp.getBindingResult().getAllErrors().forEach(error -> {
            var fieldName = ((FieldError) error).getField();
            var errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(new ErrorResponse("VALIDATION_ERROR", "Validation failed", errors));
    }
    
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> handle(DataAccessException exp) {
        log.error("Database error occurred", exp);
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(new ErrorResponse("DB_ERROR", "Database operation failed", null));
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handle(Exception exp) {
        log.error("Unexpected error", exp);
        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(new ErrorResponse("INTERNAL_ERROR", "An unexpected error occurred", null));
    }
}
```

---

### 6. **Code Dupliqué - Logique de Reunion Non-Null Répétée**
📍 **Fichier**: [services/USERS/src/main/java/com/pfe/projet/User/UserService.java](services/USERS/src/main/java/com/pfe/projet/User/UserService.java)

```java
public List<UserResponse> findAllUsers() {
    return repository.findAll()
        .stream()
        .map(user -> {
            String reunionId = user.getReunionId();
            var reunion = (reunionId != null && !reunionId.equals("DEFAULT_REUNION_ID") && !reunionId.equals("NULL"))
                ? reunionclient.findReunionById(reunionId).orElse(null)
                : null;
            
            if (reunion == null) {
                reunion = new ReunionResponse("Aucune réunion assignée", ...);
            }
            return new UserResponse(...reunion);
        })
        .collect(Collectors.toList());
}

public UserResponse findById(Long userId) {
    var user = repository.findById(userId)...
    String reunionId = user.getReunionId();
    var reunion = (reunionId != null && !reunionId.equals("DEFAULT_REUNION_ID") && !reunionId.equals("NULL"))
        ? reunionclient.findReunionById(reunionId).orElse(null)
        : null;
    
    if (reunion == null) {
        reunion = new ReunionResponse("Aucune réunion assignée", ...);
    }
    return new UserResponse(...reunion);
}
```

**Problèmes**:
- ✗ Même logique répétée plusieurs fois
- ✗ Difficile à maintenir
- ✗ Risque d'incohérence

**Solution recommandée**:
```java
private ReunionResponse getReunionOrDefault(String reunionId) {
    if (isValidReunionId(reunionId)) {
        return reunionclient.findReunionById(reunionId)
            .orElseGet(this::getDefaultReunion);
    }
    return getDefaultReunion();
}

private boolean isValidReunionId(String reunionId) {
    return StringUtils.isNotBlank(reunionId) 
        && !reunionId.equals("DEFAULT_REUNION_ID") 
        && !reunionId.equals("NULL");
}

private ReunionResponse getDefaultReunion() {
    return new ReunionResponse("Aucune réunion assignée", ...);
}

public List<UserResponse> findAllUsers() {
    return repository.findAll()
        .stream()
        .map(this::mapUserToResponse)
        .collect(Collectors.toList());
}

private UserResponse mapUserToResponse(User user) {
    ReunionResponse reunion = getReunionOrDefault(user.getReunionId());
    return new UserResponse(user.getId(), user.getNom(), ..., reunion);
}
```

---

### 7. **Kafka Consumer sans Gestion d'Erreur Appropriée**
📍 **Fichier**: [services/notifications/src/main/java/com/pfe/projet/notifications/KafkaConsumerService.java](services/notifications/src/main/java/com/pfe/projet/notifications/KafkaConsumerService.java)

```java
@KafkaListener(topics = "reunion-notification-topic", groupId = "notification-group")
public void listenToReunionNotification(String message) {
    try {
        if (message.trim().startsWith("{")) {
            ObjectMapper objectMapper = new ObjectMapper();
            ReunionNotificationDTO dto = objectMapper.readValue(message, ReunionNotificationDTO.class);
            // ... logique métier ...
        }
    } catch (JsonProcessingException e) {
        // ❌ Pas de gestion d'erreur
    }
}
```

**Problèmes**:
- ✗ Exception attrapée mais non loggée
- ✗ Pas de Dead Letter Topic (DLT)
- ✗ Pas de retry
- ✗ Message perdu silencieusement

**Solution recommandée**:
```java
@Service
@Slf4j
public class KafkaConsumerService {

    private static final int MAX_RETRIES = 3;
    
    @KafkaListener(
        topics = "reunion-notification-topic", 
        groupId = "notification-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void listenToReunionNotification(String message) {
        try {
            processNotificationMessage(message);
        } catch (JsonProcessingException e) {
            log.error("Failed to process message: {}", message, e);
            throw new KafkaException("JSON parsing failed", e);  // Enverra au DLT
        } catch (Exception e) {
            log.error("Unexpected error processing notification", e);
            throw new KafkaException("Unexpected error", e);
        }
    }

    @KafkaListener(
        topics = "reunion-notification-topic.DLT", 
        groupId = "notification-group"
    )
    public void handleDltMessage(ConsumerRecord<String, String> record) {
        log.error("Message moved to DLT - Topic: {}, Partition: {}, Offset: {}, Value: {}", 
            record.getTopic(), record.getPartition(), record.getOffset(), record.getValue());
        // Enregistrer en base pour analyse manuelle
    }

    private void processNotificationMessage(String message) throws JsonProcessingException {
        ObjectMapper objectMapper = new ObjectMapper();
        ReunionNotificationDTO dto = objectMapper.readValue(message, ReunionNotificationDTO.class);
        // ... logique métier ...
    }
}

// Configuration
@Configuration
public class KafkaConfig {
    @Bean
    public KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }
}
```

---

## 🟡 PROBLÈMES MOYENS

### 8. **Pas de Logging Structuré**

**Problèmes**:
- ✗ Beaucoup de `System.out.println()` au lieu de logger
- ✗ Pas de niveau de log approprié (INFO, WARN, ERROR)
- ✗ Difficile à analyser en production

**Exemple à corriger**:
```java
// ❌ Avant
System.out.println("📨 Message JSON brut reçu : " + message);
System.out.println("✅ Notification de création enregistrée pour l'utilisateur ID : " + dto.getUserId());

// ✅ Après
@Slf4j
public class KafkaConsumerService {
    
    public void listenToReunionNotification(String message) {
        log.debug("Raw JSON message received: {}", message);
        log.info("Creation notification recorded for user ID: {}", dto.getUserId());
    }
}
```

---

### 9. **Pas de Validation des Entrées dans les DTOs**

**Exemple**:
```java
public record UserRequest(
    Long id,
    String nom,
    String prenom,
    String email,
    String motDePasse
) {}
```

**Solution recommandée**:
```java
public record UserRequest(
    @NotNull(message = "ID cannot be null")
    Long id,
    
    @NotBlank(message = "Name cannot be blank")
    @Size(min = 2, max = 50, message = "Name must be between 2 and 50 characters")
    String nom,
    
    @NotBlank(message = "First name cannot be blank")
    @Size(min = 2, max = 50)
    String prenom,
    
    @NotBlank(message = "Email cannot be blank")
    @Email(message = "Email should be valid")
    String email,
    
    @NotBlank(message = "Password cannot be blank")
    @Size(min = 8, message = "Password must be at least 8 characters")
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).*$", 
             message = "Password must contain uppercase, lowercase and numbers")
    String motDePasse
) {}
```

---

### 10. **Configuration CORS Trop Permissive**
📍 **Fichier**: [services/USERS/src/main/java/com/pfe/projet/User/CorsConfig.java](services/USERS/src/main/java/com/pfe/projet/User/CorsConfig.java)

```java
@Configuration
public class CorsConfig {
    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                    .allowedOrigins("http://localhost:4200")
                    .allowedMethods("*")      // ❌ Toutes les méthodes
                    .allowedHeaders("*")      // ❌ Tous les headers
                    .allowCredentials(true);
            }
        };
    }
}
```

**Solution recommandée**:
```java
@Configuration
public class CorsConfig {
    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                    .allowedOrigins("${cors.allowed-origins:http://localhost:4200}")
                    .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                    .allowedHeaders("Content-Type", "Authorization")
                    .exposedHeaders("Authorization")
                    .allowCredentials(true)
                    .maxAge(3600);
            }
        };
    }
}
```

---

### 11. **Configuration Hikari Non Optimale**
📍 **Fichier**: [services/USERS/src/main/resources/application.yml](services/USERS/src/main/resources/application.yml)

```yaml
datasource:
    hikari:
      maximum-pool-size: 10  # ⚠️ Par défaut, peut être non optimal
```

**Solution recommandée**:
```yaml
datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
      idle-timeout: 600000
      auto-commit: true
      max-lifetime: 1800000
      leak-detection-threshold: 60000
```

---

## 🟢 PROBLÈMES MINEURS / POINTS À AMÉLIORER

### 12. **Utilisation Incohérente de Lombok**

```java
// ❌ Mélange de Lombok et code manuel
@EqualsAndHashCode(callSuper = true)
public class UserNotFoundException extends RuntimeException {
    private final String msg;
    
    public UserNotFoundException() {
        super("User not found");
        this.msg = "User not found";
    }
    
    public String getMsg() {
        return msg;
    }
}
```

**Solution recommandée**:
```java
@Data
@RequiredArgsConstructor
public class UserNotFoundException extends RuntimeException {
    private final String msg;
    
    public UserNotFoundException() {
        super("User not found");
        this.msg = "User not found";
    }
}
```

---

### 13. **Pas de Tests Unitaires**

**Observation**: Le projet contient peu ou pas de tests (voir les fichiers test vides)

**Solution recommandée**:
```java
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private UserMapper userMapper;
    
    @InjectMocks
    private UserService userService;
    
    @Test
    void testCreateUser_Success() {
        // Given
        UserRequest request = new UserRequest(1L, "John", "Doe", "john@example.com", "SecurePass123");
        User user = new User();
        
        when(userRepository.save(any())).thenReturn(user);
        
        // When
        Long result = userService.createUser(request);
        
        // Then
        assertNotNull(result);
        verify(userRepository, times(1)).save(any());
    }
}
```

---

### 14. **Application.yml : Configuration Hardcodée**

```yaml
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8070/eureka/  # ❌ Hardcodé
```

**Solution recommandée**:
```yaml
eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8070/eureka/}
```

---

### 15. **Pas de Dockerfile pour les Autres Services**

Le [Dockerfile](Dockerfile) au root concerne seulement le service users. Les autres services manquent de Dockerfile individuels.

**Solution recommandée** (pour chaque service):
```dockerfile
# services/getaway/Dockerfile
FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY target/getaway-0.0.1-SNAPSHOT.jar getaway.jar
EXPOSE 8222
ENTRYPOINT ["java", "-jar", "getaway.jar"]
```

---

### 16. **Pas de Health Checks dans Docker Compose**

```yaml
# ❌ Pas de health check
mysql:
    image: mysql:8.0
```

**Solution recommandée**:
```yaml
mysql:
    image: mysql:8.0
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      timeout: 20s
      retries: 10
      interval: 10s
    depends_on:
      postgres:
        condition: service_healthy
```

---

### 17. **Pas de Probes de Santé (Health Check) Configurées**

**Solution recommandée**:
```java
@Configuration
public class ActuatorConfig {
    // Les endpoints de santé sont disponibles mais non sécurisés
}
```

Ajouter à application.yml:
```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,metrics,prometheus
  endpoint:
    health:
      show-details: when-authorized
```

---

### 18. **Pas de Centralized Config Server**

```yaml
spring:
  cloud:
    config:
      enabled: false  # ❌ Config Server désactivé
```

**Problème**: Configuration décentralisée difficile à maintenir en production

---

## ✅ POINTS FORTS DU PROJET

1. **Architecture Microservices bien organisée** - Chaque service a sa propre responsabilité
2. **Utilisation de Spring Cloud** - Eureka, Gateway, OpenFeign
3. **Tracing Distribué** - Zipkin intégré
4. **Infrastructure Moderne** - Docker Compose avec tous les services nécessaires
5. **Authentification avec Keycloak** - Bonne pratique de sécurité
6. **Communication Asynchrone avec Kafka** - Bonne scalabilité
7. **Multiple Database Support** - MySQL, PostgreSQL, MongoDB appropriés

---

## 📋 RÉSUMÉ DES ACTIONS PRIORITAIRES

| Priorité | Problème | Impact | Effort |
|----------|---------|--------|--------|
| 🔴 **CRITIQUE** | Sécurité Gateway (CSRF, permitAll) | Très haut | 2h |
| 🔴 **CRITIQUE** | Mots de passe en clair en BD | Très haut | 4h |
| 🔴 **CRITIQUE** | Credentials en dur dans docker-compose | Haut | 2h |
| 🟠 **MAJEUR** | Erreur Handler incohérent | Moyen | 3h |
| 🟠 **MAJEUR** | Code dupliqué (reunion logic) | Moyen | 2h |
| 🟠 **MAJEUR** | Kafka sans DLT | Moyen | 3h |
| 🟡 **MOYEN** | Pas de validation DTOs | Moyen | 2h |
| 🟡 **MOYEN** | CORS trop permissif | Bas | 1h |
| 🟡 **MOYEN** | Pas de tests unitaires | Moyen | 8h |
| 🟢 **MINEUR** | Logging avec System.out | Bas | 1h |

---

## 🚀 PLAN D'ACTION RECOMMANDÉ

### Phase 1 : Sécurité (Semaine 1)
- [ ] Corriger SecurityConfig du Gateway
- [ ] Implémenter encryption des mots de passe (BCrypt)
- [ ] Externaliser les credentials en variables d'environnement
- [ ] Ajouter validation des DTOs

### Phase 2 : Architecture (Semaine 2)
- [ ] Refactoriser le code dupliqué
- [ ] Corriger GlobalExceptionHandler
- [ ] Ajouter Dead Letter Topic à Kafka
- [ ] Améliorer logging

### Phase 3 : Tests et Documentation (Semaine 3)
- [ ] Ajouter tests unitaires (au minimum 80% coverage)
- [ ] Créer Dockerfile pour chaque service
- [ ] Documenter les APIs avec Swagger/OpenAPI
- [ ] Créer guide de déploiement

### Phase 4 : Production Ready (Semaine 4)
- [ ] Configurer Config Server centralisé
- [ ] Ajouter health checks
- [ ] Optimiser configuration Hikari
- [ ] Mise en place du monitoring

---

## 📞 CONTACTS POUR QUESTIONS

Pour toute clarification sur cette revue de code, veuillez me contacter.

**Statut**: ✅ Revue Complétée
**Dernière mise à jour**: 25 Avril 2026
