---
sessionId: session-261123-171119-o96j
---

# Requirements

### Overview & Goals

Build a **Jira-to-PR Agent Orchestration Framework** — a composable, reusable Spring Boot-based system that automates the entire software development lifecycle using AI agents. The framework orchestrates multiple specialized AI agents to research Jira tickets, create implementation plans, execute code changes, generate tests, review work, and create pull requests — all with automated quality gates and human approval checkpoints.

### User Stories

1. **As a** developer, **I want to** trigger a workflow with a Jira ticket ID, **so that** the system researches the ticket and creates an implementation plan automatically.
2. **As a** tech lead, **I want to** review AI-generated plans in HTML format before execution, **so that** I can ensure the approach aligns with our architecture.
3. **As a** QA engineer, **I want to** ensure all code changes have comprehensive test coverage, **so that** quality is maintained automatically.
4. **As a** developer, **I want to** receive automated code reviews, **so that** best practices are enforced before PR creation.
5. **As a** team lead, **I want to** monitor workflow progress and intervene when needed, **so that** I maintain control over the automation.

### Functional Requirements

- **Jira Research**: Fetch ticket details, comments, attachments, and linked documentation from Jira and Confluence
- **Plan Generation**: Create detailed implementation plans in HTML format with technical specifications
- **Iterative Plan Review**: Automated review loop with confidence scoring until plan is approved or max iterations reached
- **Plan Execution**: AI-driven code implementation following project patterns and conventions
- **Test Generation**: Create unit, integration, and mock tests targeting 100% coverage
- **Code Review**: Automated code quality, security, and performance review
- **PR Creation**: Commit changes, push to remote, create PR/MR with proper description and links
- **Human Approval Gates**: Manual approval checkpoints before plan execution and PR creation
- **Multi-Platform Support**: Jira, Confluence, GitHub, GitLab, Bitbucket integration
- **Workflow Monitoring**: Real-time progress tracking, history, and audit logs

### Non-Functional Requirements

- **Provider-Agnostic**: Support multiple AI providers (OpenAI, Anthropic, Junie) with a unified interface
- **Recoverable**: Workflow state persistence to resume interrupted workflows
- **Observable**: Metrics, logging, and tracing for all agent actions
- **Secure**: Authentication, authorization, and secure credential management
- **Scalable**: Support concurrent workflows across multiple projects
- **Extensible**: Plugin architecture for adding new agent types and platform adapters

### Scope

**In Scope:**
- Agent orchestration framework with event-driven communication
- Core agents: Researcher, Planner, Reviewer, Executor, Test Generator, Code Reviewer, PR Creator
- Platform adapters for Jira, Confluence, GitHub, GitLab, Bitbucket
- REST API for workflow management
- HTML plan rendering
- Hybrid state management (in-memory + database)
- Comprehensive testing

**Out of Scope:**
- UI dashboard (REST API only; HTML plans rendered in browser)
- Real-time notifications (email, Slack, Teams)
- CI/CD pipeline integration
- Custom agent training or fine-tuning

# Technical Design

### Current Implementation

The project is a **Spring Boot 4.0.4** application (Java 25) with basic dependencies:
- Spring Web MVC for REST APIs
- Spring Security for authentication
- Spring Data JPA for persistence
- Hibernate for ORM
- Currently contains only a skeleton application class and a test demo file

### Key Decisions

1. **Event-Driven Architecture**: Agents communicate via Spring's `ApplicationEventPublisher` for decoupled, scalable communication
2. **Spring State Machine**: Manages workflow state transitions (RESEARCH → PLAN → REVIEW → EXECUTE → TEST → CODE_REVIEW → PR_CREATE)
3. **Hybrid State Management**: Active workflows in memory for performance; completed workflows persisted to database via JPA for audit and recovery
4. **Provider-Agnostic AI Interface**: Unified `AiProvider` interface supporting OpenAI, Anthropic, and Junie agents
5. **Plugin Architecture**: Platform adapters and agents implemented as Spring beans with strategy pattern for easy extension
6. **Review Loop Termination**: Max iterations (configurable, default 5) + confidence threshold (configurable, default 80%) to prevent infinite loops
7. **Human-in-the-Loop**: Approval gates before plan execution and PR creation to maintain human oversight

### Architecture Overview

```
mermaid
graph LR
    API[REST API] --> WS[WorkflowService]
    WS --> SM[StateMachine]
    SM -->|RESEARCH| RA[ResearcherAgent]
    SM -->|PLAN| PA[PlannerAgent]
    SM -->|REVIEW| RV[ReviewerAgent]
    SM -->|EXECUTE| EA[ExecutorAgent]
    SM -->|TEST| TA[TestGeneratorAgent]
    SM -->|CODE_REVIEW| CRA[CodeReviewAgent]
    SM -->|PR_CREATE| PCA[PRCreatorAgent]
    RA --> JP[JiraPlatform]
    RA --> CP[ConfluencePlatform]
    PA --> AI[AiProvider]
    RV --> AI
    EA --> AI
    TA --> AI
    CRA --> AI
    PCA --> GP[GitHubPlatform]
    PCA --> GLP[GitLabPlatform]
    PCA --> BP[BitbucketPlatform]
    WS --> DB[(Database)]
    WS --> HM[HumanApproval]
```

### Component Architecture

#### 1. Core Framework Layer
- **`Agent` Interface**: Defines the contract for all agents (`execute()`, `review()`, `getType()`)
- **`AgentEvent`**: Base event class for inter-agent communication
- **`WorkflowContext`**: Shared state container holding research data, plans, code changes, test results
- **`ReviewResult`**: Structured review output with feedback, confidence score, and approval status

#### 2. Workflow Engine
- **`WorkflowService`**: Orchestrates workflow lifecycle (start, pause, resume, cancel)
- **`WorkflowStateMachine`**: Spring State Machine managing state transitions
- **`EventBusService`**: Wraps Spring's event publisher for type-safe event handling
- **`WorkflowRepository`**: JPA repository for workflow persistence
- **`HumanInLoopService`**: Manages approval gates and human decisions

#### 3. Agent Implementations
- **`ResearcherAgent`**: Fetches Jira details, searches Confluence/wiki, returns structured research summary
- **`PlannerAgent`**: Consumes research, produces implementation plan with technical specs, file changes, and acceptance criteria
- **`ReviewerAgent`**: Reviews plans/code, provides structured feedback with confidence score (0-100)
- **`ExecutorAgent`**: Reads plan, creates/modifies code files following project patterns
- **`TestGeneratorAgent`**: Generates unit, integration, and mock tests targeting 100% coverage
- **`CodeReviewAgent`**: Reviews code for quality, security, performance, and best practices
- **`PRCreatorAgent`**: Commits changes, pushes to remote, creates PR/MR with description

#### 4. AI Provider Layer
- **`AiProvider` Interface**: Unified interface for AI interactions (`chat()`, `stream()`, `embed()`)
- **`OpenAiProvider`**: Integration with OpenAI API
- **`AnthropicProvider`**: Integration with Anthropic API
- **`JunieAgentProvider`**: Integration with local Junie agent framework
- **`AgentOrchestrator`**: Routes agent requests to configured AI provider

#### 5. Platform Adapters
- **`PlatformAdapter` Interface**: Contract for platform-specific operations
- **`JiraAdapter`**: REST client for Jira API (issues, comments, attachments)
- **`ConfluenceAdapter`**: Search spaces, pages, and attachments
- **`GitHubAdapter`**: Branch, commit, PR creation and management
- **`GitLabAdapter`**: Branch, commit, MR creation and management
- **`BitbucketAdapter`**: Branch, commit, PR creation and management
- **`PlatformAdapterFactory`**: Creates adapters based on configuration

#### 6. Supporting Services
- **`FileSystemService`**: Safe file operations (read, write, delete, diff)
- **`GitService`**: Git operations (status, add, commit, push, branch, diff)
- **`CoverageAnalyzer`**: Verify test coverage meets thresholds
- **`PlanRendererService`**: Convert plan to HTML with proper formatting
- **`WorkflowMonitor`**: Track progress, detect stuck workflows, enforce timeouts
- **`WorkflowRetryService`**: Exponential backoff for transient failures
- **`AuditLogger`**: Log all agent actions and decisions

### Data Models

#### Workflow Entity
```
Workflow {
    id: UUID
    jiraTicketId: String
    platformType: PlatformType
    status: WorkflowStatus
    createdAt: LocalDateTime
    updatedAt: LocalDateTime
    completedAt: LocalDateTime
    context: WorkflowContext (JSON)
    steps: List<WorkflowStep>
}
```

#### WorkflowStep Entity
```
WorkflowStep {
    id: UUID
    workflowId: UUID
    agentType: AgentType
    status: StepStatus
    input: String (JSON)
    output: String (JSON)
    confidenceScore: Integer
    duration: Long (ms)
    createdAt: LocalDateTime
}
```

#### WorkflowContext (In-Memory)
```
WorkflowContext {
    jiraDetails: JiraTicket
    researchSummary: String
    plan: PlanDocument
    codeChanges: List<FileChange>
    testResults: TestReport
    reviewFeedback: List<ReviewResult>
    prUrl: String
}
```

#### PlanDocument
```
PlanDocument {
    title: String
    description: String
    technicalSpec: String
    fileChanges: List<FileChangeSpec>
    acceptanceCriteria: List<String>
    testStrategy: String
    risks: List<String>
    htmlContent: String
}
```

### Configuration

```
yaml
jira-to-pr:
  workflow:
    max-review-iterations: 5
    confidence-threshold: 80
    timeout-minutes: 120
  ai:
    provider: openai  # openai, anthropic, junie
    model: gpt-4
    api-key: ${AI_API_KEY}
  platforms:
    jira:
      url: ${JIRA_URL}
      username: ${JIRA_USERNAME}
      token: ${JIRA_TOKEN}
    confluence:
      url: ${CONFLUENCE_URL}
      username: ${CONFLUENCE_USERNAME}
      token: ${CONFLUENCE_TOKEN}
    github:
      token: ${GITHUB_TOKEN}
    gitlab:
      url: ${GITLAB_URL}
      token: ${GITLAB_TOKEN}
    bitbucket:
      url: ${BITBUCKET_URL}
      username: ${BITBUCKET_USERNAME}
      token: ${BITBUCKET_TOKEN}
```

### API Endpoints

```
POST   /api/workflows              - Start a new workflow
GET    /api/workflows/{id}         - Get workflow status and history
GET    /api/workflows/{id}/plan    - Get plan in HTML format
POST   /api/workflows/{id}/approve - Human approval to proceed
POST   /api/workflows/{id}/cancel  - Cancel workflow
GET    /api/workflows              - List all workflows (with filters)
GET    /api/health                 - Health check with workflow engine status
```

### Review Loop Logic

1. **Plan Review Loop**:
   - Planner creates initial plan
   - Reviewer evaluates plan, assigns confidence score (0-100)
   - If score >= threshold (80%) → approve and proceed
   - If score < threshold and iterations < max → return feedback to planner
   - If iterations >= max → escalate to human for decision

2. **Code Review Loop**:
   - Executor implements code changes
   - Code Reviewer evaluates changes, assigns confidence score
   - If score >= threshold → approve and proceed to PR creation
   - If score < threshold and iterations < max → return feedback to executor
   - If iterations >= max → escalate to human for decision

### Risks & Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| AI provider rate limits | Workflow delays | Implement retry with exponential backoff, queue-based processing |
| Platform API changes | Integration breaks | Version-pinned API clients, comprehensive integration tests |
| Infinite review loops | Resource waste | Max iterations + confidence threshold + human escalation |
| Security vulnerabilities in generated code | Production risk | Code review agent with security scanning, human approval gate |
| Workflow state corruption | Data loss | Database transactions, audit logging, recovery mechanisms |
| Large codebases overwhelm AI context | Poor quality | Chunking strategy, focused context windows, incremental processing |

# Testing Strategy

### Testing Approach

Comprehensive testing strategy covering unit, integration, and end-to-end scenarios to ensure framework reliability.

### Unit Tests

**Agent Tests**:
- Mock AI provider responses to test agent logic in isolation
- Verify agent produces correct output for various inputs
- Test error handling and edge cases
- Test confidence scoring logic in reviewer agents

**Workflow Engine Tests**:
- Test state machine transitions for all valid paths
- Test event publishing and consumption
- Test workflow context management
- Test human approval gate logic

**Platform Adapter Tests**:
- Mock HTTP responses for each platform
- Test authentication and error handling
- Test data transformation and validation

**Service Tests**:
- Test `FileSystemService` operations with temporary files
- Test `GitService` with mock git repositories
- Test `CoverageAnalyzer` with sample test reports
- Test `PlanRendererService` HTML generation

### Integration Tests

**Workflow End-to-End**:
- Use test containers for Jira and GitHub mock servers
- Run complete workflow from Jira research to PR creation
- Verify state persistence and recovery
- Test concurrent workflow execution

**REST API Tests**:
- Use `MockMvc` to test all endpoints
- Verify request/response formats
- Test authentication and authorization
- Test error responses

**Platform Integration**:
- Test against real platform APIs (with test accounts)
- Verify authentication flows
- Test rate limit handling

### Test Coverage Targets

- **Unit Tests**: 90%+ line coverage
- **Integration Tests**: All critical paths covered
- **End-to-End**: Happy path and key error scenarios

### Test Infrastructure

- **Test Containers**: For database and mock services
- **WireMock**: For platform API mocking
- **JUnit 5**: Test framework
- **Mockito**: Mocking framework
- **AssertJ**: Fluent assertions
- **TestRestTemplate**: API testing
- **Coverage Reporting**: JaCoCo with quality gates

# Delivery Steps

### ✓ Step 1: Implement Project Customization Framework
Allow any project to customize agent behavior via a `.jira-to-pr.yml` config file in their repo.

- Create `ProjectCustomization` model with: coding standards, architecture rules, prompt overrides, test config, exceptions, and ignored patterns
- Create `ProjectCustomizationService` to load, validate, and merge `.jira-to-pr.yml` from the project repo
- Update `WorkflowContext` to hold `ProjectCustomization`
- Update all agents (Researcher, Planner, Reviewer, Executor, TestGenerator, CodeReview) to inject project rules into their AI prompts
- Update `WorkflowService.startWorkflow()` to accept `repositoryPath` and load customization
- Update `WorkflowController` to accept `repositoryPath` in the start request
- Add CLI support: `--repo` flag to specify project path
- Create sample `.jira-to-pr.yml` with documentation
- Create `PROJECT_CUSTOMIZATION_GUIDE.md` explaining how to customize the tool for any project

### ✓ Step 2: Implement Hybrid Customization Ingestion
Eliminate the need for manual YAML config by auto-detecting project rules, offering AI-driven onboarding, and supporting remote centralized configs.

- Create `CustomizationSource` enum: AUTO_DETECTED, YAML_FILE, AI_GENERATED, REMOTE_CONFIG, CLI_WIZARD
- Create `AutoDetectionService` to read existing project files and infer rules:
  - Java: pom.xml (dependencies, build plugins), checkstyle.xml, .editorconfig, spotbugs.xml, pmd.xml
  - JavaScript/TypeScript: package.json (dependencies, scripts), tsconfig.json, .eslintrc, .prettierrc, jest.config.js
  - Python: setup.py, pyproject.toml, .flake8, .pylintrc, tox.ini
  - General: README.md (tech stack hints), .gitignore (ignore patterns), Makefile/build.gradle
- Create `RepoAnalyzerAgent` (AI-powered) to scan repo structure, analyze code patterns, and generate suggested customization
- Create `RemoteConfigService` to fetch customization from HTTP endpoint, Confluence page, or Git repo URL
- Create `CustomizationMerger` to layer multiple sources with priority: CLI_WIZARD > YAML_FILE > REMOTE_CONFIG > AI_GENERATED > AUTO_DETECTED
- Update `ProjectCustomizationService` to use layered ingestion pipeline
- Add CLI command: `jira-to-pr init` — interactive wizard that asks guided questions and generates `.jira-to-pr.yml`
- Add CLI command: `jira-to-pr detect` — auto-detect and display inferred rules without writing config
- Add CLI command: `jira-to-pr onboard` — AI scans repo and generates suggested config for review
- Add API endpoint: POST `/api/customization/detect` — auto-detect rules for a given repo path
- Add API endpoint: POST `/api/customization/generate` — AI-generated customization suggestion
- Update `WorkflowController` to accept optional `remoteConfigUrl` parameter
- Create `CUSTOMIZATION_INGESTION_GUIDE.md` explaining all ingestion methods

### ✓ Step 3: Set Up Project Structure and Core Interfaces
Set up the project structure, dependencies, and core interfaces that define the framework's contract.

- Add dependencies: Spring State Machine, Spring Event, Jira REST Client, GitHub API, GitLab API, Bitbucket API, OpenAI/Anthropic SDK
- Create package structure: `dev.manoj.jirato.pr.agent`, `dev.manoj.jirato.pr.workflow`, `dev.manoj.jirato.pr.platform`, `dev.manoj.jirato.pr.event`
- Define core interfaces: `Agent`, `AgentEvent`, `WorkflowContext`, `ReviewResult`, `PlanDocument`
- Create enum types: `AgentType`, `WorkflowStatus`, `ReviewStatus`, `PlatformType`
- Set up configuration classes: `AgentProperties`, `PlatformProperties`, `WorkflowProperties`

### ✓ Step 4: Implement Event-Driven Workflow Engine
Implement the event bus and workflow state machine that orchestrates agent communication.

- Create `EventBusService` using Spring's `ApplicationEventPublisher` for agent-to-agent communication
- Implement `WorkflowStateMachine` using Spring State Machine with states: RESEARCH, PLAN, REVIEW, EXECUTE, TEST, CODE_REVIEW, PR_CREATE
- Create `WorkflowContext` to hold shared state between agents (Jira details, plan, code changes, test results)
- Implement `WorkflowRepository` with JPA for hybrid state persistence (active in-memory, completed to DB)
- Create `WorkflowService` to start, pause, resume, and query workflows
- Add entity classes: `Workflow`, `WorkflowStep`, `AgentOutput` with JPA annotations

### ✓ Step 5: Create AI Agent Abstraction Layer
Build the provider-agnostic AI agent interface and concrete implementations.

- Create `AiProvider` interface with methods: `chat()`, `stream()`, `embed()`
- Implement `OpenAiProvider`, `AnthropicProvider`, `JunieAgentProvider` (for local Junie integration)
- Create `AgentOrchestrator` to manage agent lifecycle and routing
- Implement `ResearcherAgent`: fetches Jira details, searches Confluence/wiki, returns research summary
- Implement `PlannerAgent`: consumes research, produces implementation plan in HTML format
- Implement `ReviewerAgent`: reviews plans/code, provides feedback with confidence score (0-100)
- Add `AgentConfiguration` to map agent types to AI providers

### ✓ Step 6: Implement Platform Adapters
Implement platform adapters for Jira, Confluence, GitHub, GitLab, and Bitbucket.

- Create `PlatformAdapter` interface with methods: `fetchTicket()`, `searchKnowledgeBase()`, `createPR()`, `commitChanges()`
- Implement `JiraAdapter`: REST client for Jira API (fetch issues, comments, attachments)
- Implement `ConfluenceAdapter`: search spaces, pages, and attachments for context
- Implement `GitHubAdapter`: create branches, commits, PRs, handle reviews
- Implement `GitLabAdapter`: create branches, commits, MRs, handle reviews
- Implement `BitbucketAdapter`: create branches, commits, PRs
- Create `PlatformAdapterFactory` to instantiate adapters based on configuration
- Add authentication support: API tokens, OAuth, PAT (Personal Access Tokens)

### ✓ Step 7: Implement Execution and Testing Agents
Implement agents that execute the plan, generate tests, and create PRs.

- Implement `ExecutorAgent`: reads plan, creates/modified code files, follows project patterns
- Implement `TestGeneratorAgent`: creates unit tests, integration tests, mock tests targeting 100% coverage
- Implement `CodeReviewAgent`: reviews code changes for quality, security, performance, best practices
- Implement `PRCreatorAgent`: commits changes, pushes to remote, creates PR/MR with proper description
- Create `FileSystemService` for safe file operations (read, write, delete, diff)
- Implement `GitService` for git operations (status, add, commit, push, branch, diff)
- Add `CoverageAnalyzer` to verify test coverage meets thresholds

### ✓ Step 8: Build REST API and Workflow Monitoring
Build REST APIs, workflow monitoring, and HTML plan rendering.

- Create `WorkflowController` REST API:
  - POST `/api/workflows` - start a new Jira-to-PR workflow
  - GET `/api/workflows/{id}` - get workflow status and history
  - GET `/api/workflows/{id}/plan` - get the generated plan in HTML
  - POST `/api/workflows/{id}/approve` - human approval to proceed
  - POST `/api/workflows/{id}/cancel` - cancel workflow
- Implement `PlanRendererService` to convert plan to HTML with proper formatting
- Create `WorkflowMonitor` to track progress, detect stuck workflows, enforce timeouts
- Add `HumanInLoopService` for approval gates (plan review, final approval)
- Implement `WorkflowHistoryService` to query past workflows and outcomes
- Add Swagger/OpenAPI documentation for all endpoints

### ✓ Step 9: Add Configuration, Security, and Observability
Add configuration, security, error handling, and observability.

- Create `application.yml` with configuration for all platforms, AI providers, and workflow settings
- Implement `@ConfigurationProperties` classes for type-safe configuration
- Add Spring Security: JWT authentication for API endpoints, role-based access
- Implement `GlobalExceptionHandler` for graceful error handling
- Add `WorkflowRetryService` with exponential backoff for transient failures
- Create `AuditLogger` to log all agent actions and decisions
- Add Micrometer metrics: workflow duration, success rate, agent performance
- Implement `HealthIndicator` for workflow engine health
- Add structured logging with MDC for workflow correlation IDs

### ✓ Step 10: Implement Comprehensive Testing
Comprehensive tests for all components and integration scenarios.

- Unit tests for all agents (mock AI provider, mock platform adapters)
- Unit tests for workflow state machine (state transitions, event handling)
- Unit tests for platform adapters (mock HTTP responses)
- Integration tests for workflow end-to-end (test containers for Jira, GitHub)
- Integration tests for REST API (MockMvc)
- Test coverage verification targeting 90%+ coverage
- Performance tests for workflow orchestration under load
- Security tests for authentication and authorization
- Create `TestConfiguration` with test doubles for all external dependencies

### ✓ Step 11: Implement Markdown File Ingestion
Allow teams to provide customization rules via Markdown documentation files (CONTRIBUTING.md, CODING_STANDARDS.md, etc.) without writing YAML.

- Add `MARKDOWN_FILE` to `CustomizationSource` enum with priority between AI_GENERATED and REMOTE_CONFIG
- Create `MarkdownIngestionService` to parse common Markdown files:
  - CONTRIBUTING.md — contribution guidelines, coding standards, PR process
  - CODING_STANDARDS.md — naming conventions, formatting rules, banned patterns
  - DEVELOPMENT.md — setup instructions, architecture overview, tech stack
  - ARCHITECTURE.md — layer structure, design patterns, dependencies
  - CODE_REVIEW.md — review checklist, focus areas, security checks
  - TESTING.md — test strategy, coverage thresholds, test frameworks
  - README.md — project description, tech stack hints
  - .github/PULL_REQUEST_TEMPLATE.md — PR template and branch strategy
- Parse strategy: extract sections by heading, map to customization fields via keyword matching
- Extract specific rules: line length, method length, banned patterns, coverage thresholds, etc.
- Integrate into `ProjectCustomizationService` pipeline as Layer 3 (after AI, before remote config)
- Add API endpoint: POST `/api/workflows/customization/parse-markdown`
- Add CLI command: `jira-to-pr markdown` — parse and display extracted rules
- Create sample `CONTRIBUTING.md` demonstrating all extractable sections
- Update `CustomizationMerger` to handle MARKDOWN_FILE source

### ✓ Step 12: Make Markdown the Primary Customization Source
Reorder customization source priorities so Markdown files take precedence over YAML config, making the tool Markdown-first.

- Reorder `CustomizationSource` enum priorities: CLI_WIZARD > MARKDOWN_FILE > YAML_FILE > REMOTE_CONFIG > AI_GENERATED > AUTO_DETECTED
- Update `ProjectCustomizationService` ingestion pipeline to process Markdown before YAML
- Update `CustomizationMerger` to respect the new priority order
- Update `PROJECT_CUSTOMIZATION_GUIDE.md` to promote Markdown as the primary method
- Update `.jira-to-pr.yml.example` to note it is now an override file, not the primary config
- Update Node.js CLI to highlight Markdown as the default customization method
- Create `MARKDOWN_FIRST_GUIDE.md` explaining the Markdown-first approach

### ✓ Step 13: Allow Direct Customization Source Selection
Let users pick any customization source directly without running the full pipeline.

- Add `Set<CustomizationSource>` parameter to `ProjectCustomizationService.loadCustomization()` — when provided, only those sources are used
- Update `WorkflowService.startWorkflow()` to accept `customizationSources` and `remoteConfigUrl` parameters
- Update `WorkflowController` to accept `customizationSources` (list) and `remoteConfigUrl` in the start request
- Add `--source` flag to Node.js CLI `start` command (repeatable, e.g., `--source YAML_FILE --source MARKDOWN_FILE`)
- Add `--remote-config` flag to Node.js CLI `start` command
- All existing behavior remains backward compatible — omitting `--source` runs all sources