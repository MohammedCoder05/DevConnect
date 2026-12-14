# Lecture 1: Introduction to Backend Engineering and Spring Boot Setup
### DevConnect | Module 1 — Spring Boot Foundations

---

## 🎯 Learning Objectives

By the end of this lecture, you will be able to:
1. Explain what backend engineering is and how it fits in a full-stack system
2. Describe the difference between the Spring Framework and Spring Boot
3. Understand what Maven does and how `pom.xml` is structured
4. Bootstrap a Spring Boot project using Spring Initializr
5. Run a Spring Boot application and verify a live REST endpoint
6. Follow a proper Git workflow for this course

---

## 1. What Is Backend Engineering?

### Definition
**Backend engineering** is the discipline of designing, building, and maintaining the server-side components of a software application — the systems that store data, enforce business rules, process requests, and communicate with clients (web browsers, mobile apps, other services).

### The Full-Stack Picture

When a user opens DevConnect in their browser and clicks "View Profiles," here is what happens:

```
Browser (Frontend)
    │
    │  HTTP Request: GET https://api.devconnect.io/api/v1/developers
    ▼
Backend Server (Spring Boot)
    │  Receives the request
    │  Validates authentication
    │  Calls the database
    │  Formats the response
    ▼
Database (PostgreSQL)
    │  Returns rows from the developers table
    ▼
Backend Server
    │  Converts rows to JSON
    ▼
Browser (Frontend)
    │  Renders the profile cards
```

The backend is the middle layer. It is responsible for:
- **Routing** — deciding which code handles which URL
- **Business logic** — enforcing rules ("a developer cannot join their own project")
- **Data persistence** — reading and writing to the database
- **Security** — authenticating users and authorizing actions
- **Communication** — sending well-structured HTTP responses

### Why Does the Backend Exist Separately?

**Reason 1 — Security.** You cannot put database credentials in a browser. The backend acts as a secure intermediary.

**Reason 2 — Shared logic.** The same API can serve a web app, a mobile app, and a third-party integration simultaneously.

**Reason 3 — Scale.** You can scale backend servers independently from frontends.

**Reason 4 — Data integrity.** Business rules and validation live in one place, not duplicated across every client.

---

## 2. Why Spring Boot?

### The Framework Landscape

Every backend needs to solve the same set of problems: routing HTTP requests, parsing JSON, managing database connections, handling errors, securing endpoints. Rather than solve these from scratch, developers use **frameworks** — pre-built libraries and tools that handle the infrastructure so engineers can focus on product logic.

| Language | Common Frameworks |
|----------|------------------|
| Java | **Spring Boot**, Quarkus, Micronaut |
| Python | Django, FastAPI, Flask |
| JavaScript | Express, NestJS, Hapi |
| Go | Gin, Echo, Fiber |
| Ruby | Rails, Sinatra |

### Why Spring Boot Specifically?

Spring Boot dominates enterprise Java backend development. Companies like Netflix, Flipkart, LinkedIn, Amazon, and Goldman Sachs use Spring Boot for critical services. Reasons:

- **Maturity** — Spring Framework has been production-battle-tested since 2003
- **Ecosystem** — integrates with every major database, cloud platform, message queue, and security standard
- **Convention over configuration** — sensible defaults that work out of the box
- **Auto-configuration** — detects libraries on the classpath and configures them automatically
- **Embedded server** — ships with Tomcat built in; no external installation needed
- **Production features** — health checks, metrics, logging, externalized configuration are first-class

### Spring Framework vs Spring Boot

This distinction confuses nearly every beginner. They are NOT the same thing.

**Spring Framework** is a comprehensive Java application framework launched in 2003. It provides dependency injection, data access, web MVC, AOP (Aspect-Oriented Programming), transaction management, and much more. However, configuring Spring Framework manually requires large amounts of XML or Java configuration.

**Spring Boot** is an opinionated layer built on top of Spring Framework, released in 2014. It adds:

| Feature | What It Does |
|---------|-------------|
| **Auto-configuration** | Detects what's on the classpath and wires things up automatically |
| **Starter dependencies** | Bundled dependency groups (e.g., `spring-boot-starter-web` brings in Tomcat, Spring MVC, Jackson) |
| **Embedded server** | Tomcat, Jetty, or Undertow baked into the JAR — no separate server install |
| **Opinionated defaults** | Pre-configured settings for common scenarios |
| **Spring Initializr** | Web tool to generate a ready-to-run project in seconds |

> **Analogy:** Spring Framework is a powerful engine. Spring Boot is the car with the engine already installed, the GPS configured, and the seat adjusted.

---

## 3. Maven and Dependency Management

### What Is Maven?

**Maven** is a build automation tool for Java projects. It performs three key jobs:

1. **Dependency management** — downloads libraries (JARs) from the internet and caches them
2. **Build lifecycle** — compiles code, runs tests, packages the app
3. **Project standardization** — enforces a consistent project structure

Think of Maven like `npm` for JavaScript or `pip` for Python, but more opinionated about project structure.

### The Maven Build Lifecycle

```
validate   → check that pom.xml is correct
compile    → compile .java files to .class files
test       → run unit tests
package    → create a JAR or WAR file
verify     → run integration checks
install    → put the JAR in the local Maven cache (~/.m2)
deploy     → send the JAR to a remote artifact repository
```

For daily development you mostly care about `compile`, `test`, and `package`.

### The pom.xml File

**pom.xml** (Project Object Model) is Maven's configuration file. It lives in the root of your project and describes everything about your project: its name, Java version, dependencies, and build plugins.

Here is the `pom.xml` for DevConnect after generation from Spring Initializr:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
             https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <!-- Parent POM: inherits Spring Boot's dependency management -->
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.0</version>
        <relativePath/>
    </parent>

    <!-- Project coordinates -->
    <groupId>com.devconnect</groupId>
    <artifactId>devconnect</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>devconnect</name>
    <description>Developer Collaboration Platform</description>

    <!-- Java version -->
    <properties>
        <java.version>17</java.version>
    </properties>

    <!-- Dependencies -->
    <dependencies>
        <!-- Spring Web: includes Tomcat, Spring MVC, Jackson JSON -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
            <!-- No version! The parent POM manages compatible versions -->
        </dependency>

        <!-- Test dependencies -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <!-- Maven plugins -->
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

**Key concepts in pom.xml:**

- **`<parent>`** — inherits dependency versions from `spring-boot-starter-parent`. This is why you don't write version numbers on Spring Boot dependencies — the parent already pins compatible versions.
- **`<groupId>`** — your organization's reverse domain name. `com.devconnect` follows the convention.
- **`<artifactId>`** — the project's unique name. Becomes the JAR filename.
- **`<version>`** — your project's version. `SNAPSHOT` means "in development."
- **`<scope>test</scope>`** — this dependency is only available during `mvn test`. It won't be included in the production JAR.

### Starter Dependencies

A **starter dependency** is a curated bundle of related dependencies. Instead of listing 10 separate Jackson, Tomcat, and Spring MVC dependencies, you add one starter:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>
```

This single line pulls in: Spring MVC, Jackson (JSON parsing), Tomcat (embedded server), Spring Core, Spring Context, validation APIs, and more.

Common starters we'll use in this course:

| Starter | What It Provides |
|---------|----------------|
| `spring-boot-starter-web` | REST APIs, Tomcat, Jackson |
| `spring-boot-starter-data-jpa` | Hibernate, JPA, database access |
| `spring-boot-starter-security` | Authentication, authorization |
| `spring-boot-starter-validation` | Bean Validation API |
| `spring-boot-starter-test` | JUnit 5, Mockito, MockMvc |

---

## 4. Spring Initializr: Bootstrapping DevConnect

### What Is Spring Initializr?

**Spring Initializr** (start.spring.io) is an official tool that generates a ready-to-run Spring Boot project with your chosen dependencies, packaging, and metadata pre-configured. It eliminates all manual scaffolding.

### Step-by-Step: Creating the DevConnect Project

Open [https://start.spring.io](https://start.spring.io) in your browser.

Configure as follows:

| Field | Value |
|-------|-------|
| Project | Maven |
| Language | Java |
| Spring Boot | 3.2.x (latest stable) |
| Group | `com.devconnect` |
| Artifact | `devconnect` |
| Name | `devconnect` |
| Description | Developer Collaboration Platform |
| Package name | `com.devconnect` |
| Packaging | Jar |
| Java | 17 |

Add dependencies: click **ADD DEPENDENCIES** and add **Spring Web**.

Click **GENERATE**. A zip file downloads. Unzip it and open the folder in IntelliJ IDEA.

---

## 5. Spring Boot Architecture: What Happens at Startup

When you run a Spring Boot application, here is the precise sequence:

```
1. JVM executes main() in DevconnectApplication.java

2. @SpringBootApplication triggers three things:
   a. @Configuration  → this class can define beans
   b. @EnableAutoConfiguration → scan classpath and auto-configure
   c. @ComponentScan  → scan com.devconnect.** for @Component classes

3. Spring ApplicationContext is created
   → All @Component, @Service, @Repository, @Controller classes are found
   → Beans are instantiated
   → Dependencies are injected

4. Auto-configuration runs
   → Detects spring-boot-starter-web on classpath
   → Configures embedded Tomcat server on port 8080
   → Configures Jackson ObjectMapper for JSON
   → Configures DispatcherServlet for request routing

5. Tomcat starts on port 8080

6. Application is ready to receive HTTP requests
```

---

## 6. Project Structure Deep Dive

After unzipping from Spring Initializr, your project looks like this:

```
devconnect/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/devconnect/
│   │   │       └── DevconnectApplication.java    ← entry point
│   │   └── resources/
│   │       ├── application.properties            ← app configuration
│   │       ├── static/                           ← static files (CSS, JS, images)
│   │       └── templates/                        ← Thymeleaf templates (not used here)
│   └── test/
│       └── java/
│           └── com/devconnect/
│               └── DevconnectApplicationTests.java
├── .gitignore
├── mvnw                                          ← Maven Wrapper (Unix)
├── mvnw.cmd                                      ← Maven Wrapper (Windows)
└── pom.xml
```

### Key Files Explained

**`DevconnectApplication.java`** — The entry point. The `main()` method is where the JVM starts.

```java
package com.devconnect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DevconnectApplication {

    public static void main(String[] args) {
        SpringApplication.run(DevconnectApplication.class, args);
    }
}
```

`@SpringBootApplication` is a composite annotation combining:
- `@Configuration` — marks this as a source of bean definitions
- `@EnableAutoConfiguration` — tells Spring Boot to auto-configure based on classpath
- `@ComponentScan` — scans `com.devconnect` and all sub-packages for Spring components

**Critical rule:** The main class MUST be in the root package (`com.devconnect`). If it is in a sub-package, `@ComponentScan` will not find your controllers and services.

---

**`application.properties`** — The central configuration file. Currently empty, but we will populate it throughout the course.

```properties
# Server configuration
server.port=8080
spring.application.name=devconnect

# These will be added later:
# spring.datasource.url=...
# jwt.secret=...
```

---

**`mvnw` / `mvnw.cmd`** — The Maven Wrapper scripts. They download a specific Maven version if not installed. This ensures everyone on the team uses the same Maven version.

```bash
# Instead of: mvn spring-boot:run
# Use:
./mvnw spring-boot:run

# Build JAR:
./mvnw package

# Run tests:
./mvnw test
```

---

## 7. Package Structure Convention

As we build DevConnect, we will organize code into packages by layer. Set this up now:

```
com.devconnect/
├── DevconnectApplication.java
├── controller/          ← HTTP layer: receives requests, sends responses
├── service/             ← Business logic layer
│   └── impl/            ← Service implementations
├── repository/          ← Data access layer: talks to database
├── model/               ← JPA entities (database-mapped classes)
├── dto/                 ← Data Transfer Objects
│   ├── request/         ← Incoming request bodies
│   └── response/        ← Outgoing response bodies
├── exception/           ← Custom exception classes
├── config/              ← Spring configuration classes
├── security/            ← Security filters and config
└── util/                ← Utility classes
```

Create these folders in `src/main/java/com/devconnect/` now. They start empty but will fill up across lectures.

---

## 8. Live Coding: DevConnect's First Endpoint

### Create the Health Controller

Create a new file: `src/main/java/com/devconnect/controller/HealthController.java`

```java
package com.devconnect.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * HealthController provides a simple endpoint to verify the backend is running.
 * This is the first endpoint in DevConnect.
 */
@RestController   // ← Marks this class as a REST API controller
                  //   (combines @Controller + @ResponseBody)
public class HealthController {

    /**
     * GET /health
     * Returns a simple status message.
     */
    @GetMapping("/health")
    public String health() {
        return "DevConnect backend is live!";
    }

    /**
     * GET /api/v1/status
     * Returns structured status information as JSON.
     */
    @GetMapping("/api/v1/status")
    public Map<String, Object> status() {
        Map<String, Object> status = new HashMap<>();
        status.put("service", "devconnect");
        status.put("status", "running");
        status.put("version", "1.0.0");
        status.put("timestamp", LocalDateTime.now().toString());
        return status;
    }
}
```

### Annotation Definitions

**`@RestController`**
- Definition: Marks a class as a Spring MVC controller where every method returns data (not a view name). It is a shortcut for `@Controller + @ResponseBody`.
- Effect: Spring registers this class as a request handler. Jackson automatically serializes return values to JSON.
- Use case: All REST API controllers in DevConnect use this annotation.

**`@GetMapping("/health")`**
- Definition: Maps HTTP GET requests to `/health` to this method.
- It is shorthand for `@RequestMapping(value = "/health", method = RequestMethod.GET)`.
- Use case: Any endpoint that only reads data (safe, idempotent) uses `@GetMapping`.

### Running the Application

In IntelliJ IDEA, click the green Run button next to `DevconnectApplication.main()`, or run from terminal:

```bash
./mvnw spring-boot:run
```

Watch the console output:

```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/
 :: Spring Boot ::                (v3.2.0)

... DevconnectApplication : Starting DevconnectApplication
... DevconnectApplication : Started DevconnectApplication in 1.842 seconds
... o.s.b.w.embedded.tomcat.TomcatWebServer : Tomcat started on port(s): 8080
```

### Verify the Endpoint

Open Postman or your browser:

```
GET http://localhost:8080/health
→ Response: "DevConnect backend is live!"

GET http://localhost:8080/api/v1/status
→ Response:
{
  "service": "devconnect",
  "status": "running",
  "version": "1.0.0",
  "timestamp": "2024-01-15T10:30:15.123"
}
```

DevConnect's backend is officially live.

---

## 9. How Spring Boot Auto-Configuration Works

Understanding auto-configuration is key to understanding why Spring Boot "just works."

When `spring-boot-starter-web` is on the classpath, Spring Boot runs `WebMvcAutoConfiguration`. Here is what it does automatically:

```
Detects: spring-web, spring-webmvc on classpath
Configures:
  ✓ DispatcherServlet  → central request routing servlet (registered at "/")
  ✓ Jackson ObjectMapper → converts Java objects ↔ JSON
  ✓ ContentNegotiationStrategy → decides response format based on Accept header
  ✓ ResourceHandlerRegistry → serves static files from /static/
  ✓ HttpMessageConverters → handles JSON, XML, form data

Detects: tomcat-embed-core on classpath
Configures:
  ✓ TomcatServletWebServerFactory → starts Tomcat on port 8080
```

You can see all auto-configuration decisions at startup by adding this to `application.properties`:

```properties
logging.level.org.springframework.boot.autoconfigure=DEBUG
```

This prints a conditions evaluation report — every auto-configuration that ran and every one that was skipped and why.

---

## 10. application.properties Configuration Keys

For this lecture, your `application.properties` should look like this:

```properties
# Application name (used in logs and Actuator)
spring.application.name=devconnect

# Server port (default is 8080)
server.port=8080

# Show full exception details in browser (dev only — disable in production)
server.error.include-message=always
server.error.include-binding-errors=always
```

**Key point:** `application.properties` uses flat key-value format. Spring Boot reads this file at startup and populates `Environment` — all configuration properties. You can inject any property into your code using `@Value("${property.key}")`.

---

## 11. Git & GitHub Workflow

### Initial Setup

Every lecture you will commit your code to GitHub. Start now.

```bash
# Initialize a new git repository in your project root
git init

# Stage all files
git add .

# Create the first commit
git commit -m "feat: initialize DevConnect Spring Boot project"

# Create main branch
git branch -M main

# Connect to your GitHub repository
git remote add origin https://github.com/<your-username>/devconnect.git

# Push
git push -u origin main
```

### Commit Message Convention

We follow **Conventional Commits** — a standard used by Google, Microsoft, and Atlassian:

```
<type>: <short description>

Types:
  feat     → new feature
  fix      → bug fix
  refactor → code restructured, behavior unchanged
  test     → add or update tests
  docs     → documentation only
  chore    → build system, dependency updates

Examples:
  feat: add developer profile creation endpoint
  fix: correct HTTP status code for duplicate email
  refactor: extract business logic into DeveloperService
  test: add unit tests for DeveloperService
```

### .gitignore

Your Spring Initializr project includes a `.gitignore`. Verify it contains:

```
# Maven build output
target/

# IDE files
.idea/
*.iml
.DS_Store

# Environment variables (NEVER commit these)
.env
application-local.properties
```

---

## 12. Common Mistakes in This Lecture

### Mistake 1: Main class not in root package

```
// WRONG — @ComponentScan will not find controllers in sibling packages
package com.devconnect.app;

// CORRECT — must be in the root package
package com.devconnect;
```

### Mistake 2: Using `@Controller` instead of `@RestController` for APIs

```java
// WRONG — returns a view name, not JSON data
@Controller
public class HealthController {
    @GetMapping("/health")
    public String health() {
        return "health"; // Spring looks for a template named "health"!
    }
}

// CORRECT
@RestController
public class HealthController {
    @GetMapping("/health")
    public String health() {
        return "DevConnect is live!"; // returned as a string response body
    }
}
```

### Mistake 3: Port conflict

If the app fails to start with `Port 8080 was already in use`:

```properties
# application.properties
server.port=8081
```

Or kill the process on port 8080:
```bash
# Mac/Linux
lsof -ti:8080 | xargs kill -9

# Windows
netstat -ano | findstr 8080
taskkill /PID <pid> /F
```

### Mistake 4: Editing pom.xml without reloading Maven

After changing `pom.xml`, always click **Maven > Reload Project** in IntelliJ's sidebar, or run:
```bash
./mvnw dependency:resolve
```

---

## 13. What We Built

At the end of this lecture, DevConnect has:
- A running Spring Boot server on port 8080
- A `GET /health` endpoint returning a text message
- A `GET /api/v1/status` endpoint returning JSON
- A Maven project with proper package structure
- Code pushed to GitHub

**What is missing:** The server returns hardcoded responses. It cannot accept data from clients, store anything, or serve real developer profiles. That is what Lecture 2 solves.

---

## 📝 Assignment — Feature Tickets

### Required
**TICKET-001:** Add a `GET /api/v1/status` endpoint that returns a JSON object with keys `service`, `status`, `version`, and `timestamp`. The timestamp should be the current server time in ISO format.

**TICKET-002:** Add `server.port`, `spring.application.name`, and `app.version=1.0.0` to `application.properties`. Inject `app.version` into the status endpoint using `@Value("${app.version}")` and return it in the response.

### Stretch Goal
**TICKET-003:** Add a `GET /api/v1/ping` endpoint that accepts a `?name=` query parameter and returns `"Hello, <name>! DevConnect is ready."`. If name is not provided, return `"Hello, World!"`.

---

## 📚 Definitions Summary

| Term | Definition |
|------|-----------|
| **Backend** | Server-side components: APIs, business logic, database access |
| **Spring Framework** | Comprehensive Java application framework (2003) |
| **Spring Boot** | Opinionated wrapper over Spring Framework with auto-config (2014) |
| **Auto-configuration** | Spring Boot detects classpath contents and configures itself |
| **Starter dependency** | Curated bundle of related dependencies (e.g., `spring-boot-starter-web`) |
| **Maven** | Java build tool and dependency manager |
| **pom.xml** | Maven's project configuration file |
| **Embedded server** | Tomcat bundled into the application JAR |
| **`@SpringBootApplication`** | Composite annotation enabling component scan, auto-config, bean registration |
| **`@RestController`** | Marks a class as an HTTP controller that returns data (not views) |
| **`@GetMapping`** | Maps a method to handle HTTP GET requests at a specified path |
| **ApplicationContext** | Spring's container that manages beans and their dependencies |
