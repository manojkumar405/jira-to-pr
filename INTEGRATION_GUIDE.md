# Integrating the Jira-to-PR Agent Framework

This guide explains how to integrate the Jira-to-PR Agent Orchestration Framework into any project. The framework is a **Spring Boot-based, composable system** that automates the software development lifecycle using AI agents — from Jira research to PR creation.

There are **three integration approaches**, from easiest to most flexible:

1. **Standalone Service** — Run the framework as a separate service and interact via REST API (recommended for most teams)
2. **Maven Dependency** — Package the framework as a JAR and add it as a dependency to your Spring Boot project
3. **Source Code Copy** — Copy the framework source directly into your project

---

## Approach 1: Standalone Service (Recommended)

Run the framework as an independent Spring Boot application. Your project communicates with it via REST API calls.

### Why choose this?
- **Zero code changes** to your existing project
- **Single instance** serves multiple projects
- **Easy to upgrade** — update the framework without touching your code
- **Centralized configuration** — all API keys and credentials in one place

### Step 1: Build and Run the Framework

```bash
cd spring-boot-demo
./mvnw clean package -DskipTests
java -jar target/spring-boot-demo-0.0.1-SNAPSHOT.jar
```

### Step 2: Configure Environment Variables

Set the required environment variables before starting:

```bash
# AI Provider (required)
export AI_API_KEY="your-openai-or-anthropic-api-key"

# Jira (required for research)
export JIRA_URL="https://your-company.atlassian.net"
export JIRA_USERNAME="your-email@example.com"
export JIRA_TOKEN="your-jira-api-token"

# Confluence (optional, for research context)
export CONFLUENCE_URL="https://your-company.atlassian.net"
export CONFLUENCE_USERNAME="your-email@example.com"
export CONFLUENCE_TOKEN="your-confluence-api-token"

# GitHub (required for PR creation)
export GITHUB_TOKEN="your-github-personal-access-token"

# GitLab (optional)
export GITLAB_URL="https://gitlab.example.com"
export GITLAB_TOKEN="your-gitlab-token"

# Bitbucket (optional)
export BITBUCKET_URL="https://bitbucket.example.com"
export BITBUCKET_USERNAME="your-username"
export BITBUCKET_TOKEN="your-bitbucket-app-password"
```

### Step 3: Configure application.yml (Optional Overrides)

The framework reads from `src/main/resources/application.yml`. Key configurable settings:

```yaml
jira-to-pr:
  workflow:
    max-review-iterations: 5      # Max plan review loop iterations
    confidence-threshold: 80      # Min confidence score (0-100) to auto-approve
    timeout-minutes: 120          # Workflow timeout
  ai:
    provider: openai              # openai, anthropic, or junie
    model: gpt-4                  # AI model to use
    max-tokens: 4096
    temperature: 0.7
```

### Step 4: Use the REST API

The framework exposes these endpoints on `http://localhost:8080`:

#### Start a Workflow

```bash
curl -X POST http://localhost:8080/api/workflows \
  -H "Content-Type: application/json" \
  -d '{"jiraTicketId": "PROJ-123", "platform": "GITHUB"}'
```

Response:
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "jiraTicketId": "PROJ-123",
  "platformType": "GITHUB",
  "status": "RESEARCHING",
  "createdAt": "2025-11-23T18:00:00"
}
```

#### Check Workflow Status

```bash
curl http://localhost:8080/api/workflows/{workflow-id}
```

#### View the Generated Plan (HTML)

```bash
curl http://localhost:8080/api/workflows/{workflow-id}/plan \
  -o plan.html
open plan.html  # macOS
```

#### Approve the Plan (Human Gate)

```bash
curl -X POST http://localhost:8080/api/workflows/{workflow-id}/approve
```

#### Cancel a Workflow

```bash
curl -X POST http://localhost:8080/api/workflows/{workflow-id}/cancel
```

#### List All Workflows

```bash
curl http://localhost:8080/api/workflows
```

#### Health Check

```bash
curl http://localhost:8080/actuator/health
```

### Step 5: Integrate with Your CI/CD or Scripts

Example: A GitHub Actions workflow that triggers the framework:

```yaml
name: Jira to PR
on:
  issues:
    types: [opened]

jobs:
  jira-to-pr:
    runs-on: ubuntu-latest
    steps:
      - name: Start workflow
        run: |
          curl -X POST http://YOUR-FRAMEWORK-URL/api/workflows \
            -H "Content-Type: application/json" \
            -d '{"jiraTicketId": "${{ github.event.issue.number }}", "platform": "GITHUB"}'
```

---

## Approach 2: Maven Dependency

Package the framework as a reusable JAR and add it to any Spring Boot project.

### Why choose this?
- **Tight integration** — access `WorkflowService` directly from your code
- **Programmatic control** — start workflows, check status, and handle events in code
- **Shared Spring context** — agents and services are Spring beans in your application

### Step 1: Install the Framework Locally

From the framework project root:

```bash
cd spring-boot-demo
./mvnw clean install -DskipTests
```

This installs the JAR to your local Maven repository: `~/.m2/repository/dev/manoj/spring-boot-demo/0.0.1-SNAPSHOT/`

### Step 2: Add the Dependency

In your project's `pom.xml`:

```xml
<dependency>
    <groupId>dev.manoj</groupId>
    <artifactId>spring-boot-demo</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

### Step 3: Ensure Component Scanning

The framework uses Spring annotations (`@Component`, `@Service`, `@Configuration`). Your main application class must scan the `dev.manoj.jirato.pr` package:

**Option A:** Your application is in a parent package (e.g., `dev.manoj`):
```java
// Already works — @SpringBootApplication scans dev.manoj and all sub-packages
@SpringBootApplication
public class MyApplication { }
```

**Option B:** Your application is in a different package — add explicit scanning:
```java
@SpringBootApplication(scanBasePackages = {"com.yourcompany.app", "dev.manoj.jirato.pr"})
public class MyApplication { }
```

### Step 4: Configure the Framework

Add the framework's configuration to your `application.yml`:

```yaml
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

### Step 5: Use the WorkflowService in Your Code

```java
@Service
public class MyFeatureService {

    private final WorkflowService workflowService;

    public MyFeatureService(WorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    public void handleNewJiraTicket(String ticketId) {
        // Start a workflow programmatically
        Workflow workflow = workflowService.startWorkflow(ticketId, PlatformType.GITHUB);

        // Check status later
        Workflow status = workflowService.getWorkflow(workflow.getId());

        // Get the plan
        PlanDocument plan = workflowService.getPlan(workflow.getId());
    }
}
```

### Step 6: Required Dependencies

The framework requires these Spring Boot starters. Ensure your project includes them:

```xml
<!-- Core Spring Boot -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webmvc</artifactId>
</dependency>

<!-- Spring State Machine (for workflow orchestration) -->
<dependency>
    <groupId>org.springframework.statemachine</groupId>
    <artifactId>spring-statemachine-starter</artifactId>
    <version>4.0.0</version>
</dependency>

<!-- Database (H2 for dev, or your preferred DB) -->
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>runtime</scope>
</dependency>

<!-- Platform APIs (include only what you need) -->
<dependency>
    <groupId>org.kohsuke</groupId>
    <artifactId>github-api</artifactId>
    <version>1.318</version>
</dependency>
<dependency>
    <groupId>org.gitlab4j</groupId>
    <artifactId>gitlab4j-api</artifactId>
    <version>5.8.0</version>
</dependency>

<!-- AI Providers (include only what you need) -->
<dependency>
    <groupId>com.openai</groupId>
    <artifactId>openai-java</artifactId>
    <version>0.26.0</version>
</dependency>
<dependency>
    <groupId>com.anthropic</groupId>
    <artifactId>anthropic-java</artifactId>
    <version>0.8.0</version>
</dependency>
```

### Step 7: Database Configuration

The framework uses JPA entities (`Workflow`, `WorkflowStep`). Configure a data source:

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:jirato
    driver-class-name: org.h2.Driver
  jpa:
    hibernate:
      ddl-auto: update
```

For production, replace H2 with PostgreSQL, MySQL, etc.

---

## Approach 3: Source Code Copy

Copy the `dev.manoj.jirato.pr` package directly into your project.

### Why choose this?
- **Full control** — modify agents, add custom logic, or extend behavior
- **No dependency management** — everything is in your codebase
- **Custom packaging** — integrate only the parts you need

### Step 1: Copy the Source

```bash
# From your project root, copy the entire package
cp -r spring-boot-demo/src/main/java/dev/manoj/jirato/pr/ \
       your-project/src/main/java/dev/manoj/jirato/pr/
```

### Step 2: Copy the Configuration

```bash
# Copy application.yml settings into your project's application.yml
# (Merge the jira-to-pr section into your existing config)
```

### Step 3: Add Dependencies

Add all dependencies from the framework's `pom.xml` to your project's `pom.xml` (see Step 6 in Approach 2).

### Step 4: Verify Component Scanning

Ensure your `@SpringBootApplication` class scans the `dev.manoj.jirato.pr` package (see Step 3 in Approach 2).

---

## Customizing the Framework

### Adding a Custom Agent

Implement the `Agent` interface and annotate with `@Component`:

```java
package com.yourcompany.custom;

import dev.manoj.jirato.pr.agent.Agent;
import dev.manoj.jirato.pr.model.AgentType;
import dev.manoj.jirato.pr.model.WorkflowContext;
import org.springframework.stereotype.Component;

@Component
public class CustomSecurityAgent implements Agent {

    @Override
    public AgentType getType() {
        return AgentType.CODE_REVIEWER; // or create a new type
    }

    @Override
    public void execute(WorkflowContext context) {
        // Your custom logic here
        // Access context.getPlan(), context.getCodeChanges(), etc.
    }
}
```

Spring will auto-register it via component scanning.

### Adding a Custom Platform Adapter

Implement the `PlatformAdapter` interface:

```java
@Component
public class CustomPlatformAdapter implements PlatformAdapter {

    @Override
    public PlatformType getPlatformType() {
        return PlatformType.GITHUB; // or a custom type
    }

    @Override
    public String createPullRequest(String sourceBranch, String targetBranch, String title, String description) {
        // Your implementation
        return "pr-url";
    }
}
```

### Adding a Custom AI Provider

Implement the `AiProvider` interface:

```java
@Component
public class CustomAiProvider implements AiProvider {

    @Override
    public String chat(String prompt) {
        // Call your AI service
        return response;
    }

    @Override
    public String getProviderName() {
        return "custom";
    }
}
```

---

## Workflow Lifecycle Overview

Understanding the workflow helps you integrate effectively:

```
1. START (POST /api/workflows)
   └─> ResearcherAgent fetches Jira ticket + Confluence context

2. PLAN
   └─> PlannerAgent creates implementation plan

3. REVIEW LOOP (auto-repeats up to max-review-iterations)
   ├─> ReviewerAgent scores the plan (0-100)
   ├─> Score >= confidence_threshold → APPROVED
   └─> Score < threshold → PlannerAgent refines → repeat

4. HUMAN APPROVAL GATE (POST /api/workflows/{id}/approve)
   └─> Wait for manual approval before execution

5. EXECUTE
   └─> ExecutorAgent implements code changes

6. TEST
   └─> TestGeneratorAgent creates unit/integration tests

7. CODE REVIEW LOOP (auto-repeats)
   ├─> CodeReviewAgent reviews changes
   ├─> Score >= threshold → APPROVED
   └─> Score < threshold → ExecutorAgent fixes → repeat

8. CREATE PR
   └─> PRCreatorAgent commits, pushes, and creates PR
```

---

## Security Considerations

### API Authentication

The framework includes Spring Security with JWT authentication. To secure the REST endpoints:

```yaml
# Add to application.yml
jira-to-pr:
  security:
    jwt-secret: "your-secret-key-here"
    jwt-expiration: 3600000  # 1 hour in milliseconds
```

### API Token Management

- Store all API tokens in environment variables or a secrets manager (Vault, AWS Secrets Manager)
- Never commit tokens to version control
- Use separate tokens for each platform with minimal required permissions

### Required Platform Permissions

| Platform   | Minimum Permissions Needed                  |
|------------|---------------------------------------------|
| Jira       | Read issues, read comments                  |
| Confluence | Read pages, search spaces                   |
| GitHub     | repo (full), pull_requests                  |
| GitLab     | api, read_repository, write_repository      |
| Bitbucket  | Repository: Read/Write, Pull Requests: Read/Write |

---

## Troubleshooting

### Framework not auto-discovered

**Problem:** Agents or services are not being picked up by Spring.
**Solution:** Ensure `@SpringBootApplication` scans the `dev.manoj.jirato.pr` package. Either place your main class in a parent package or use `scanBasePackages`.

### "Workflow already exists for ticket"

**Problem:** Duplicate workflow for the same Jira ticket.
**Solution:** The framework prevents duplicate workflows. Cancel or complete the existing workflow first, or use a different ticket ID.

### AI provider errors

**Problem:** `AiProvider` returns empty or errors.
**Solution:** Verify `AI_API_KEY` is set and the provider (`openai`, `anthropic`, `junie`) is correctly configured in `application.yml`.

### Database errors

**Problem:** JPA entity errors on startup.
**Solution:** Ensure `spring.jpa.hibernate.ddl-auto` is set to `update` or `create` and the data source is configured.

---

## Quick Reference: File Structure

```
src/main/java/dev/manoj/jirato/pr/
├── agent/                    # AI Agent implementations
│   ├── Agent.java            # Core interface
│   ├── AiProvider.java       # AI provider interface
│   ├── AgentOrchestrator.java
│   ├── ResearcherAgent.java
│   ├── PlannerAgent.java
│   ├── ReviewerAgent.java
│   ├── ExecutorAgent.java
│   ├── TestGeneratorAgent.java
│   ├── CodeReviewAgent.java
│   ├── PRCreatorAgent.java
│   ├── OpenAiProvider.java
│   ├── AnthropicProvider.java
│   └── JunieAgentProvider.java
├── config/                   # Configuration
│   ├── ApplicationConfiguration.java
│   └── JiraToPrProperties.java
├── controller/               # REST API
│   └── WorkflowController.java
├── event/                    # Event-driven communication
│   ├── AgentEvent.java
│   ├── ResearchCompleteEvent.java
│   ├── PlanCompleteEvent.java
│   ├── ReviewCompleteEvent.java
│   ├── ExecuteCompleteEvent.java
│   ├── TestCompleteEvent.java
│   ├── CodeReviewCompleteEvent.java
│   └── PRCreateCompleteEvent.java
├── exception/                # Error handling
│   └── GlobalExceptionHandler.java
├── model/                    # Data models
│   ├── AgentType.java
│   ├── WorkflowStatus.java
│   ├── StepStatus.java
│   ├── PlatformType.java
│   ├── ReviewStatus.java
│   ├── WorkflowContext.java
│   ├── PlanDocument.java
│   ├── ReviewResult.java
│   ├── FileChange.java
│   ├── FileChangeSpec.java
│   ├── JiraTicket.java
│   └── TestReport.java
├── platform/                 # Platform adapters
│   ├── PlatformAdapter.java
│   ├── PlatformAdapterFactory.java
│   ├── JiraAdapter.java
│   ├── ConfluenceAdapter.java
│   ├── GitHubAdapter.java
│   ├── GitLabAdapter.java
│   └── BitbucketAdapter.java
├── security/                 # Security config
│   └── SecurityConfig.java
├── service/                  # Core services
│   ├── WorkflowService.java
│   ├── EventBusService.java
│   ├── FileSystemService.java
│   ├── GitService.java
│   └── CoverageAnalyzer.java
└── workflow/                 # Workflow engine
    ├── Workflow.java          # JPA entity
    ├── WorkflowStep.java      # JPA entity
    ├── WorkflowRepository.java
    └── WorkflowStepRepository.java
```

---

## Summary

| Approach          | Best For                          | Code Changes | Complexity |
|-------------------|-----------------------------------|-------------|------------|
| Standalone Service| Most teams, CI/CD integration     | None        | Low        |
| Maven Dependency  | Tight integration, programmatic   | Minimal     | Medium     |
| Source Code Copy  | Full customization                | Full access | High       |

**Recommendation:** Start with **Approach 1 (Standalone Service)** to evaluate the framework. Once integrated into your workflow, switch to **Approach 2 (Maven Dependency)** if you need programmatic control, or **Approach 3 (Source Copy)** if you need deep customization.
