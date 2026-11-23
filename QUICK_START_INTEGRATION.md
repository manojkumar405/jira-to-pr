# Quick Start: Integrate Jira-to-PR into Your Spring Boot Project

This example shows how to add the Jira-to-PR framework to an existing Spring Boot project using the **Maven Dependency** approach.

## Prerequisites

- Java 21+
- Maven 3.8+
- An AI API key (OpenAI, Anthropic, or local Junie)
- Jira and GitHub access tokens

## Step 1: Install the Framework

```bash
cd /path/to/spring-boot-demo
./mvnw clean install -DskipTests
```

## Step 2: Create Your Project

```bash
mkdir my-app && cd my-app
```

## Step 3: Add the Dependency

Create `pom.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.0.4</version>
    </parent>
    
    <groupId>com.example</groupId>
    <artifactId>my-app</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    
    <properties>
        <java.version>21</java.version>
    </properties>
    
    <dependencies>
        <!-- Your app's dependencies -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        
        <!-- Jira-to-PR Framework -->
        <dependency>
            <groupId>dev.manoj</groupId>
            <artifactId>spring-boot-demo</artifactId>
            <version>0.0.1-SNAPSHOT</version>
        </dependency>
    </dependencies>
    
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

## Step 4: Create the Main Class

Create `src/main/java/com/example/myapp/MyApplication.java`:

```java
package com.example.myapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// IMPORTANT: scanBasePackages must include dev.manoj.jirato.pr
@SpringBootApplication(scanBasePackages = {"com.example.myapp", "dev.manoj.jirato.pr"})
public class MyApplication {
    public static void main(String[] args) {
        SpringApplication.run(MyApplication.class, args);
    }
}
```

## Step 5: Configure the Framework

Create `src/main/resources/application.yml`:

```yaml
spring:
  application:
    name: my-app
  datasource:
    url: jdbc:h2:mem:jirato
    driver-class-name: org.h2.Driver
  jpa:
    hibernate:
      ddl-auto: update

jira-to-pr:
  workflow:
    max-review-iterations: 5
    confidence-threshold: 80
    timeout-minutes: 120
  ai:
    provider: openai
    model: gpt-4
    api-key: ${AI_API_KEY}
  platforms:
    jira:
      url: ${JIRA_URL}
      username: ${JIRA_USERNAME}
      token: ${JIRA_TOKEN}
    github:
      token: ${GITHUB_TOKEN}
```

## Step 6: Use the Framework

Create `src/main/java/com/example/myapp/JiraHandler.java`:

```java
package com.example.myapp;

import dev.manoj.jirato.pr.model.PlatformType;
import dev.manoj.jirato.pr.model.WorkflowContext;
import dev.manoj.jirato.pr.service.WorkflowService;
import dev.manoj.jirato.pr.workflow.Workflow;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/jira")
public class JiraHandler {

    private final WorkflowService workflowService;

    public JiraHandler(WorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PostMapping("/{ticketId}")
    public Workflow startJiraWorkflow(@PathVariable String ticketId) {
        return workflowService.startWorkflow(ticketId, PlatformType.GITHUB);
    }

    @GetMapping("/status/{workflowId}")
    public Workflow getStatus(@PathVariable String workflowId) {
        return workflowService.getWorkflow(java.util.UUID.fromString(workflowId));
    }
}
```

## Step 7: Run It

```bash
export AI_API_KEY="sk-your-key"
export JIRA_URL="https://your-company.atlassian.net"
export JIRA_USERNAME="you@example.com"
export JIRA_TOKEN="your-jira-token"
export GITHUB_TOKEN="ghp_your-token"

./mvnw spring-boot:run
```

## Step 8: Test It

```bash
# Start a workflow
curl -X POST http://localhost:8080/jira/PROJ-123

# Check status
curl http://localhost:8080/jira/status/{workflow-id}

# View plan (from the framework's controller)
curl http://localhost:8080/api/workflows/{workflow-id}/plan -o plan.html
```

## Done!

The framework is now integrated. All REST endpoints from `WorkflowController` are available at `/api/workflows/*`, and you can use `WorkflowService` programmatically in your code.
