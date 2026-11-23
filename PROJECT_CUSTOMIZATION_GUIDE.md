# Project Customization Guide

Every project has its own coding standards, architecture patterns, and exceptions to the rules. The Jira-to-PR framework adapts to **your** project automatically — no config file required.

## Markdown-First Approach

**You likely already have a customization file.** If your project has a `CONTRIBUTING.md`, `CODING_STANDARDS.md`, `ARCHITECTURE.md`, or similar documentation, the framework reads it automatically.

```
Your Project/
├── src/
├── pom.xml
├── CONTRIBUTING.md       ← Primary source: your rules in Markdown
├── CODING_STANDARDS.md   ← Also read automatically
└── .jira-to-pr.yml       ← Optional: advanced overrides only
```

The framework ingests customization from multiple sources, merged by priority:

| Priority | Source | Description |
|----------|--------|-------------|
| 1 (Highest) | CLI Wizard | Interactive `jira-to-pr init` answers |
| 2 | **Markdown Files** | **CONTRIBUTING.md, CODING_STANDARDS.md, etc. — primary source** |
| 3 | YAML File | `.jira-to-pr.yml` for advanced overrides |
| 4 | Remote Config | Centralized config from HTTP/Confluence |
| 5 | AI Generated | AI-scanned repo suggestions |
| 6 (Lowest) | Auto-Detected | Inferred from pom.xml, package.json, etc. |

**Markdown rules override YAML.** Write your rules in human-readable Markdown; use YAML only for fine-grained overrides that Markdown can't express.

## Quick Start

### Option 1: Use Your Existing Documentation (Recommended)

If your project has `CONTRIBUTING.md` or similar docs, **no setup is needed**. Just point the workflow at your repo:

**CLI:**
```bash
jira-to-pr start --ticket PROJ-123 --repo /path/to/your/project
```

**REST API:**
```bash
curl -X POST http://localhost:8080/api/workflows \
  -H "Content-Type: application/json" \
  -d '{
    "jiraTicketId": "PROJ-123",
    "platform": "GITHUB",
    "repositoryPath": "/path/to/your/project"
  }'
```

The framework will:
1. Auto-detect rules from `pom.xml`, `package.json`, `.editorconfig`, etc.
2. Parse your Markdown documentation files
3. Check for `.jira-to-pr.yml` overrides (if it exists)
4. Merge all sources — Markdown rules win over YAML

### Option 2: Write a CONTRIBUTING.md

If you don't have documentation yet, create a `CONTRIBUTING.md` in your repo root:

```markdown
# Contributing

## Coding Standards

- Use 4-space indentation, no tabs
- Max line length: 120 characters
- Max method length: 50 lines
- Never use System.out.println or e.printStackTrace()

## Architecture

- Layer structure: Controller → Service → Repository
- No circular dependencies between layers
- Use DTOs for all API endpoints

## Testing

- Framework: JUnit 5 with Mockito
- Coverage threshold: 90%
- Use Arrange-Act-Assert pattern
```

### Option 3: Advanced YAML Overrides

For precise control (agent prompt overrides, exception rules), add a `.jira-to-pr.yml`:

```bash
cp .jira-to-pr.yml.example /path/to/your/project/.jira-to-pr.yml
```

The YAML file is **optional** and serves as a supplement to your Markdown docs, not a replacement.

## Configuration Reference

### `projectName` & `description`
Identify your project so agents understand the context.

```yaml
projectName: "Payment Service"
description: "Handles payment processing for e-commerce orders using Stripe and PayPal."
```

### `globalInstructions`
Instructions appended to **every** agent's prompt. Use this for project-wide rules.

```yaml
globalInstructions: |
  This is a production-critical service. All changes must be backward-compatible.
  Never break existing API contracts without explicit migration plans.
```

### `ignorePatterns`
Files and directories agents must **never** modify.

```yaml
ignorePatterns:
  - "src/main/java/com/example/config/SecurityConfig.java"
  - "**/generated/**"
  - "*.md"
```

### `codingStandards`
Rules enforced by the **Executor** and **Code Reviewer** agents.

| Field | Description | Example |
|-------|-------------|---------|
| `styleGuide` | Overall coding style | "Google Java Style Guide" |
| `namingConventions` | Naming rules | "PascalCase for classes, camelCase for methods" |
| `formattingRules` | Formatting requirements | "4-space indent, no tabs" |
| `documentationRequirements` | Doc requirements | "Javadoc on all public methods" |
| `importOrder` | Import sorting | "java.*, org.springframework.*, com.example.*" |
| `maxLineLength` | Max characters per line | `120` |
| `maxMethodLength` | Max lines per method | `50` |
| `maxClassLength` | Max lines per class | `500` |
| `bannedPatterns` | Code patterns to avoid | `["System.out.println", "e.printStackTrace()"]` |
| `requiredAnnotations` | Annotations that must be present | `["@Service on service classes"]` |

### `architectureRules`
Architecture constraints enforced by **Planner**, **Executor**, and **Reviewer** agents.

| Field | Description | Example |
|-------|-------------|---------|
| `layerStructure` | Layered architecture rules | "Controller → Service → Repository" |
| `dependencyRules` | Dependency constraints | "No circular dependencies" |
| `designPatterns` | Required design patterns | "Repository, DTO, Strategy" |
| `frameworkConventions` | Framework-specific rules | "Spring Boot 3.x, Java 21" |
| `databaseConventions` | Database rules | "UUID primary keys, @Version for locking" |
| `apiConventions` | API design rules | "RESTful, ProblemDetail for errors" |
| `securityRequirements` | Security rules | "No hardcoded credentials" |
| `allowedDependencies` | Approved dependencies | `["spring-boot-starter-web"]` |
| `bannedDependencies` | Forbidden dependencies | `["commons-lang", "joda-time"]` |
| `packageStructure` | Package layout | `["com.example.controller", "com.example.service"]` |

### `promptOverrides`
Override the system prompt for any specific agent. Your override is **appended** to the default prompt — it doesn't replace it.

```yaml
promptOverrides:
  planner: |
    Always consider database migration impact and API versioning.
  executor: |
    Use DTOs for all API endpoints. Never expose entities directly.
  reviewer: |
    Check for N+1 query problems and missing @Transactional annotations.
  codeReviewer: |
    Focus on thread safety and proper Optional usage.
  testGenerator: |
    Use Arrange-Act-Assert pattern. Name tests: should<X>When<Y>().
  researcher: |
    Search for related tickets in the same epic before researching.
  prCreator: |
    Include the Jira ticket link in the PR description.
```

### `testConfig`
Test generation rules for the **TestGenerator** agent.

| Field | Description | Example |
|-------|-------------|---------|
| `framework` | Test framework | "JUnit 5 with Mockito" |
| `testNamingConvention` | Test method naming | "shouldReturnOrderWhenIdIsValid()" |
| `mockStrategy` | How to mock dependencies | "@DataJpaTest for repos, @WebMvcTest for controllers" |
| `coverageThreshold` | Minimum coverage % | `85.0` |
| `requireUnitTests` | Require unit tests | `true` |
| `requireIntegrationTests` | Require integration tests | `true` |
| `testAnnotations` | Required annotations | `["ExtendWith(MockitoExtension.class)"]` |
| `testStructure` | Test organization | "Arrange-Act-Assert" |

### `codeReviewConfig`
Code review rules for the **Code Reviewer** agent.

| Field | Description | Example |
|-------|-------------|---------|
| `focusAreas` | What to focus on | "Business logic, error handling" |
| `securityChecks` | Security review items | "SQL injection, XSS prevention" |
| `performanceChecks` | Performance review items | "N+1 queries, caching" |
| `styleChecks` | Style review items | "Consistent with codebase" |
| `minConfidenceScore` | Minimum score to approve | `85` |
| `requiredChecks` | Mandatory checks | `["Verify all new methods have tests"]` |
| `bannedPatterns` | Patterns that fail review | `["Optional.get() without isPresent()"]` |

### `exceptionRules`
Define exceptions to standard rules for specific files or packages.

```yaml
exceptionRules:
  - rule: "Legacy code may use older patterns"
    reason: "Migration in progress"
    affectedPackages:
      - "com.example.legacy"
  - rule: "Performance-critical methods may exceed maxMethodLength"
    reason: "Complex algorithm"
    affectedFiles:
      - "src/main/java/com/example/InventoryCalculationService.java"
```

### `repositoryInfo`
Repository metadata for context-aware agents.

| Field | Description | Example |
|-------|-------------|---------|
| `primaryLanguage` | Main language | "Java 21" |
| `buildTool` | Build system | "Maven" |
| `packageManager` | Package manager | "Maven Central" |
| `ciCdPipeline` | CI/CD system | "GitHub Actions" |
| `branchStrategy` | Branching model | "Trunk-based development" |
| `prTemplate` | PR description template | Markdown template |

## Examples by Project Type

### Spring Boot Microservice

```yaml
projectName: "Order Service"
globalInstructions: |
  Follow our microservice patterns. Each service owns its database.
  Use gRPC for inter-service communication, REST for external APIs.

codingStandards:
  bannedPatterns:
    - "System.out.println"
    - "@Component (use @Service, @Repository, @Controller instead)"

architectureRules:
  layerStructure: |
    Controller → Service → Repository → Entity
    No direct database access from controllers.
  frameworkConventions: |
    Spring Boot 3.x, Java 21, Spring Data JPA

testConfig:
  framework: "JUnit 5 with Mockito"
  coverageThreshold: 90.0
```

### Frontend React Project

```yaml
projectName: "Admin Dashboard"
globalInstructions: |
  React 18 with TypeScript. Use functional components with hooks.
  No class components. Use Tailwind CSS for styling.

codingStandards:
  styleGuide: "Airbnb JavaScript Style Guide"
  bannedPatterns:
    - "any"
    - "var"
    - "console.log"
  requiredAnnotations:
    - "TypeScript interfaces for all props"

architectureRules:
  designPatterns: |
    - Container/Presentational pattern
    - Custom hooks for shared logic
    - Context API for global state

testConfig:
  framework: "Jest with React Testing Library"
  coverageThreshold: 80.0
```

### Python Data Pipeline

```yaml
projectName: "Data Processing Pipeline"
globalInstructions: |
  Python 3.11+. Use type hints everywhere. Follow PEP 8.
  All data transformations must be idempotent.

codingStandards:
  styleGuide: "PEP 8 with Black formatter"
  maxLineLength: 88
  bannedPatterns:
    - "print()"
    - "except: pass"

architectureRules:
  designPatterns: |
    - Pipeline pattern for data transformations
    - Strategy pattern for different data sources

testConfig:
  framework: "pytest"
  coverageThreshold: 95.0
```

## How Agents Use Customization

### Researcher Agent
- Reads `globalInstructions` for project context
- Applies `promptOverrides.researcher` if defined

### Planner Agent
- Reads `globalInstructions`, `architectureRules`, and `repositoryInfo`
- Applies `promptOverrides.planner` if defined
- Uses architecture rules to constrain the plan

### Reviewer Agent
- Reads `globalInstructions` and `architectureRules`
- Applies `promptOverrides.reviewer` if defined
- Reviews plans against your architecture constraints

### Executor Agent
- Reads `globalInstructions`, `codingStandards`, `architectureRules`, and `repositoryInfo`
- Applies `promptOverrides.executor` if defined
- Generates code that follows your standards

### TestGenerator Agent
- Reads `globalInstructions`, `codingStandards`, and `testConfig`
- Applies `promptOverrides.testGenerator` if defined
- Generates tests using your framework and conventions

### Code Reviewer Agent
- Reads `globalInstructions`, `codingStandards`, and `codeReviewConfig`
- Applies `promptOverrides.codeReviewer` if defined
- Reviews code against your specific rules

### PR Creator Agent
- Uses `repositoryInfo.prTemplate` for PR descriptions
- Applies `promptOverrides.prCreator` if defined

## Tips

1. **Start small**: Begin with `globalInstructions` and `ignorePatterns`, then add more sections as you see what the agents produce.

2. **Iterate**: Run a workflow, review the output, and refine your config. The first version won't be perfect.

3. **Be specific**: Instead of "write good code", say "use try-with-resources for all resource handling".

4. **Reference existing code**: Point agents to specific files as examples: "Follow the pattern in `OrderController.java`".

5. **Use exception rules wisely**: Only add exceptions when truly needed. Overuse defeats the purpose.

6. **Version control it**: Commit `.jira-to-pr.yml` to your repository so the whole team benefits.

7. **Keep it maintainable**: Review and update your config as your project evolves.

## Troubleshooting

### My rules aren't being applied
- Verify the file is named exactly `.jira-to-pr.yml` (not `.jira-to-pr.yaml`)
- Check that `--repo` points to the directory containing the file
- Look at the server logs: `Loaded customization for project: <name>`

### Agents ignore my coding standards
- Make sure your rules are in the correct section (`codingStandards` for code style, `architectureRules` for structure)
- Be explicit — vague rules are harder for AI to follow

### Config file not found
- The framework searches upward from the repo path. Place `.jira-to-pr.yml` in the repo root.
- Check file permissions — the framework process must be able to read it.

## File Location

The example config is at `.jira-to-pr.yml.example` in the framework root. Copy it to your project and customize:

```bash
cp .jira-to-pr.yml.example /path/to/your/project/.jira-to-pr.yml
```
