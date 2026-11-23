# Jira-to-PR Agent Orchestration Framework

[![Java](https://img.shields.io/badge/Java-21%2B-ED8B00?style=flat&logo=openjdk)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.4-6DB33F?style=flat&logo=springboot)](https://spring.io/projects/spring-boot)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.0-3178C6?style=flat&logo=typescript)](https://www.typescriptlang.org/)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**Automate the entire software development lifecycle using AI agents** — from Jira ticket research to pull request creation.

The Jira-to-PR framework orchestrates multiple specialized AI agents to research Jira tickets, create implementation plans, execute code changes, generate tests, review work, and create pull requests — all with automated quality gates and human approval checkpoints.

## ✨ Features

- **🔍 AI-Powered Research** — Agents research Jira tickets, Confluence pages, and wiki documentation
- **📋 Smart Planning** — AI generates detailed implementation plans in HTML format
- **🔄 Iterative Review Loops** — Plans and code are reviewed until confidence threshold is met
- **⚡ Code Execution** — AI implements code changes following project-specific patterns
- **🧪 Test Generation** — Automatic unit, integration, and mock tests targeting 100% coverage
- **👀 Code Review** — Automated quality, security, and performance review
- **📦 PR Creation** — Commits, pushes, and creates PRs/MRs with proper descriptions
- **🔀 Multi-Platform** — Supports Jira, Confluence, GitHub, GitLab, and Bitbucket
- **🤖 Provider-Agnostic AI** — Works with OpenAI, Anthropic, or local Junie agents
- **📝 Markdown-First Customization** — Project rules from CONTRIBUTING.md, no YAML needed
- **🖥️ CLI Tool** — TypeScript/Node.js CLI for easy workflow management
- **🔌 REST API** — Full API for integration with CI/CD pipelines

## 🏗️ Architecture

```
┌─────────────┐     ┌──────────────────┐     ┌─────────────────┐
│  REST API   │────▶│  Workflow Engine  │────▶│  State Machine  │
│   & CLI     │     │  (Event-Driven)   │     │  (7 States)     │
└─────────────┘     └──────────────────┘     └─────────────────┘
                              │                       │
                              ▼                       ▼
                    ┌──────────────────┐     ┌─────────────────┐
                    │   AI Agents      │     │  Platform       │
                    │  (7 Specialized) │     │  Adapters       │
                    └──────────────────┘     └─────────────────┘
                              │                       │
                              ▼                       ▼
                    ┌──────────────────┐     ┌─────────────────┐
                    │  AI Providers    │     │  Jira, GitHub,  │
                    │ (OpenAI, etc.)   │     │ GitLab, etc.    │
                    └──────────────────┘     └─────────────────┘
```

### Agent Pipeline

```
Researcher → Planner → Reviewer (loop) → Executor → Test Generator
     → Code Reviewer (loop) → PR Creator
```

### Workflow States

1. **RESEARCH** — Gather context from Jira, Confluence, and project docs
2. **PLAN** — Create detailed implementation plan
3. **REVIEW** — Iterative plan review with confidence scoring
4. **EXECUTE** — Implement code changes
5. **TEST** — Generate comprehensive tests
6. **CODE_REVIEW** — Automated code quality review
7. **PR_CREATE** — Commit, push, and create pull request

## 🚀 Quick Start

### Prerequisites

- **Java 21+** for the backend
- **Node.js 18+** for the CLI
- **Maven 3.8+** for building
- **AI Provider API key** (OpenAI, Anthropic, or Junie)
- **Platform credentials** (Jira, GitHub, etc.)

### 1. Build and Run the Backend

```bash
# Clone the repository
git clone https://github.com/manojkumar405/jira-to-pr.git
cd jira-to-pr

# Build the project
./mvnw clean package -DskipTests

# Set required environment variables
export AI_API_KEY="your-openai-api-key"
export JIRA_URL="https://your-company.atlassian.net"
export JIRA_USERNAME="you@example.com"
export JIRA_TOKEN="your-jira-token"
export GITHUB_TOKEN="your-github-token"

# Run the application
java -jar target/spring-boot-demo-0.0.1-SNAPSHOT.jar
```

### 2. Install the CLI

```bash
cd cli-node
npm install
npm run build

# Link globally for easy access
npm link

# Verify installation
jira-to-pr --help
```

### 3. Start a Workflow

```bash
# Start a workflow for a Jira ticket
jira-to-pr start --ticket PROJ-123

# Watch progress in real-time
jira-to-pr start --ticket PROJ-123 --watch

# With project customization
jira-to-pr start --ticket PROJ-123 --repo /path/to/your/project
```

## 📡 REST API

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/workflows` | POST | Start a new workflow |
| `/api/workflows/{id}` | GET | Get workflow status and history |
| `/api/workflows/{id}/plan` | GET | View the generated plan in HTML |
| `/api/workflows/{id}/approve` | POST | Human approval to proceed |
| `/api/workflows/{id}/cancel` | POST | Cancel a running workflow |
| `/api/workflows` | GET | List all workflows |
| `/api/workflows/customization/detect` | POST | Auto-detect project rules |
| `/api/workflows/customization/generate` | POST | AI-generated customization |
| `/api/workflows/customization/parse-markdown` | POST | Parse Markdown docs for rules |

### Example: Start a Workflow

```bash
curl -X POST http://localhost:8080/api/workflows \
  -H "Content-Type: application/json" \
  -d '{
    "jiraTicketId": "PROJ-123",
    "platform": "GITHUB",
    "repositoryPath": "/path/to/project"
  }'
```

### Example: View Plan in Browser

```bash
# Using CLI
jira-to-pr plan --id <workflow-id>

# Using API
curl http://localhost:8080/api/workflows/<workflow-id>/plan > plan.html
open plan.html
```

## 🖥️ CLI Commands

| Command | Description |
|---------|-------------|
| `start` | Start a new workflow |
| `status` | Get workflow status |
| `list` | List all workflows |
| `plan` | View plan in HTML |
| `approve` | Approve workflow |
| `cancel` | Cancel workflow |
| `watch` | Watch workflow progress |
| `detect` | Auto-detect project rules |
| `onboard` | AI-generated config |
| `markdown` | Parse Markdown docs |

### CLI Options

```bash
# Start with specific customization sources
jira-to-pr start --ticket PROJ-123 --source MARKDOWN_FILE --source YAML_FILE

# Use remote config
jira-to-pr start --ticket PROJ-123 --remote-config https://config-server/rules.yml

# Watch with custom polling interval
jira-to-pr watch --id <workflow-id> --delay 5
```

## ⚙️ Customization

The framework adapts to any project's rules, architecture, and standards. **No YAML config needed** — just write good documentation.

### Markdown-First Approach (Recommended)

Simply maintain documentation files in your repo:

- **CONTRIBUTING.md** — Coding standards, architecture, testing guidelines
- **CODING_STANDARDS.md** — Naming conventions, formatting rules
- **ARCHITECTURE.md** — Layer structure, design patterns
- **CODE_REVIEW.md** — Review checklist, security checks
- **TESTING.md** — Test strategy, coverage thresholds

The framework automatically parses these files and injects the rules into AI agent prompts.

### Customization Sources

| Source | Priority | Description |
|--------|----------|-------------|
| **CLI Wizard** | Highest | Interactive setup via `jira-to-pr init` |
| **Markdown Files** | High | CONTRIBUTING.md, CODING_STANDARDS.md, etc. |
| **YAML File** | Medium | `.jira-to-pr.yml` for advanced overrides |
| **Remote Config** | Medium | Centralized config from HTTP/Confluence |
| **AI Generated** | Low | AI scans repo and suggests rules |
| **Auto-Detected** | Lowest | Parsed from pom.xml, package.json, etc. |

### Select Specific Sources

```bash
# Use only Markdown files
jira-to-pr start --ticket PROJ-123 --source MARKDOWN_FILE

# Use only YAML config
jira-to-pr start --ticket PROJ-123 --source YAML_FILE

# Use AI analysis only
jira-to-pr start --ticket PROJ-123 --source AI_GENERATED

# Combine multiple sources
jira-to-pr start --ticket PROJ-123 --source MARKDOWN_FILE --source YAML_FILE
```

### Example: CONTRIBUTING.md

```markdown
# Contributing

## Coding Standards
- Line length: 120 characters
- Method length: 50 lines maximum
- Use camelCase for Java, snake_case for Python

## Architecture
- Layered architecture: Controller → Service → Repository
- No direct database access from controllers
- Use DTOs for API boundaries

## Testing
- Minimum 80% code coverage
- Unit tests for all service methods
- Integration tests for API endpoints

## Code Review Checklist
- [ ] No hardcoded credentials
- [ ] Proper error handling
- [ ] Logging at appropriate levels
- [ ] Tests pass locally
```

## 🔧 Configuration

All configuration is done via environment variables or `application.yml`:

```yaml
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
    github:
      token: ${GITHUB_TOKEN}
```

## 📦 Integration

### Standalone Service (Recommended)

Run the framework as a separate service and interact via REST API or CLI. Zero code changes to your project.

### Maven Dependency

```bash
# Install the framework locally
./mvnw clean install -DskipTests
```

```xml
<!-- Add to your project's pom.xml -->
<dependency>
    <groupId>dev.manoj</groupId>
    <artifactId>spring-boot-demo</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

```java
// Enable component scanning
@SpringBootApplication(scanBasePackages = {"com.yourcompany.app", "dev.manoj.jirato.pr"})
public class MyApplication { }
```

### Source Code Integration

Copy the `dev.manoj.jirato.pr` package into your project for full customization.

## 🧪 Testing

```bash
# Run Java backend tests
./mvnw test

# Run Node.js CLI tests
cd cli-node && npm test
```

## 📚 Documentation

- **[Project Customization Guide](PROJECT_CUSTOMIZATION_GUIDE.md)** — How to customize agent behavior
- **[Markdown First Guide](MARKDOWN_FIRST_GUIDE.md)** — Markdown-first customization approach
- **[CLI Usage Guide](CLI_USAGE_GUIDE.md)** — Complete CLI reference
- **[Integration Guide](INTEGRATION_GUIDE.md)** — How to integrate with your projects
- **[Quick Start](QUICK_START_INTEGRATION.md)** — Step-by-step integration example

## 🛡️ Security

- JWT authentication for API endpoints
- Role-based access control
- Secure credential management via environment variables
- Code review agent with security scanning
- Human approval gates before execution and PR creation

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

Please read [CONTRIBUTING.md](CONTRIBUTING.md) for details on our code of conduct and development process.

## 📄 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

## 🙏 Acknowledgments

- **Spring Boot** for the excellent Java framework
- **Spring State Machine** for workflow management
- **OpenAI** and **Anthropic** for AI provider APIs
- **Junie** for local agent integration
- **Commander.js** and **Chalk** for the CLI

## 📞 Support

- **Issues**: [GitHub Issues](https://github.com/manojkumar405/jira-to-pr/issues)
- **Discussions**: [GitHub Discussions](https://github.com/manojkumar405/jira-to-pr/discussions)
- **Email**: manojmalathkar@gmail.com
