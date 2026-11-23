# Jira-to-PR CLI

A command-line interface for the **Jira-to-PR Agent Orchestration Framework**. The CLI communicates with the backend REST API to manage AI-driven workflows from Jira research to PR creation.

## Quick Start

### 1. Build the CLI

```bash
./mvnw package -DskipTests
```

### 2. Start the Backend Server

```bash
java -jar target/spring-boot-demo-0.0.1-SNAPSHOT.jar
```

### 3. Use the CLI

```bash
# Using the launcher script
./jira-to-pr start --ticket PROJ-123 --platform GITHUB

# Or directly with Java
java -jar target/spring-boot-demo-0.0.1-SNAPSHOT-cli.jar start --ticket PROJ-123
```

## Commands

### `start` — Start a new workflow

Starts a new AI-driven workflow for a Jira ticket.

```bash
jira-to-pr start --ticket PROJ-123 --platform GITHUB
```

**Options:**
| Option | Short | Description | Default |
|--------|-------|-------------|---------|
| `--ticket` | `-t` | Jira ticket ID (required) | — |
| `--platform` | `-p` | Platform: GITHUB, GITLAB, BITBUCKET | GITHUB |
| `--server` | `-s` | Backend server URL | http://localhost:8080 |
| `--watch` | `-w` | Watch progress after starting | false |

**Example with watch:**
```bash
jira-to-pr start -t PROJ-123 -p GITHUB -w
```

---

### `status` — Check workflow status

Display the current status of a workflow.

```bash
jira-to-pr status --id 550e8400-e29b-41d4-a716-446655440000
```

**Output:**
```
Fetching workflow status...

Workflow: 550e8400-e29b-41d4-a716-446655440000
Ticket:   PROJ-123
Platform: GITHUB
Status:   PLANNING
Created:  2025-11-23T18:00:00

⏳ Workflow is in progress: PLANNING
```

---

### `list` — List all workflows

Show all workflows in a formatted table.

```bash
jira-to-pr list
```

**Output:**
```
WORKFLOWS
─────────────────────────────────────────────────────────────────
ID                                   TICKET          STATUS
─────────────────────────────────────────────────────────────────
550e8400-e29b-41d4-a716-446655440000 PROJ-123        COMPLETED
650e8400-e29b-41d4-a716-446655440001 PROJ-124        PLANNING
─────────────────────────────────────────────────────────────────
```

**Raw JSON output:**
```bash
jira-to-pr list --raw
```

---

### `plan` — View the generated plan

Fetch the AI-generated implementation plan and open it in your browser.

```bash
jira-to-pr plan --id 550e8400-e29b-41d4-a716-446655440000
```

**Options:**
| Option | Short | Description | Default |
|--------|-------|-------------|---------|
| `--id` | `-i` | Workflow ID (required) | — |
| `--output` | `-o` | Save to specific file | `plan_<id>.html` |
| `--browser` | `-b` | Force open in browser | false |

**Save to file without opening:**
```bash
jira-to-pr plan -i 550e8400-e29b-41d4-a716-446655440000 -o my-plan.html
```

---

### `approve` — Approve a workflow

Give human approval to proceed past an approval gate.

```bash
jira-to-pr approve --id 550e8400-e29b-41d4-a716-446655440000
```

**Output:**
```
Approving workflow: 550e8400-e29b-41d4-a716-446655440000
✓ Workflow approved! The agent will continue execution.
```

---

### `cancel` — Cancel a workflow

Stop a running workflow.

```bash
jira-to-pr cancel --id 550e8400-e29b-41d4-a716-446655440000
```

**Output:**
```
Cancelling workflow: 550e8400-e29b-41d4-a716-446655440000
✓ Workflow cancelled.
```

---

### `watch` — Monitor workflow progress

Poll the workflow status in real-time until completion.

```bash
jira-to-pr watch --id 550e8400-e29b-41d4-a716-446655440000
```

**Options:**
| Option | Short | Description | Default |
|--------|-------|-------------|---------|
| `--id` | `-i` | Workflow ID (required) | — |
| `--delay` | `-d` | Polling interval in seconds | 5 |

**Output:**
```
Watching workflow: 550e8400-e29b-41d4-a716-446655440000
Press Ctrl+C to stop watching.

  Status: PLANNING
  Status: REVIEWING
  Status: WAITING_FOR_APPROVAL → Waiting for human approval
  Run: jira-to-pr approve --id 550e8400-e29b-41d4-a716-446655440000
  Run: jira-to-pr cancel --id 550e8400-e29b-41d4-a716-446655440000

Waiting for approval...
```

## Typical Workflow

```bash
# 1. Start a workflow and watch it
jira-to-pr start -t PROJ-123 -p GITHUB -w

# 2. When plan is ready, view it in browser
jira-to-pr plan -i <workflow-id>

# 3. Approve the plan to proceed
jira-to-pr approve -i <workflow-id>

# 4. Continue watching
jira-to-pr watch -i <workflow-id>

# 5. Check final status
jira-to-pr status -i <workflow-id>
```

## Configuration

### Server URL

Set the backend server URL per command or use the default:

```bash
# Per command
jira-to-pr start -t PROJ-123 -s http://my-server:8080

# Set as environment variable (future enhancement)
export JIRA_TO_PR_SERVER="http://my-server:8080"
```

### Backend Requirements

The CLI requires a running Jira-to-PR backend server. See [INTEGRATION_GUIDE.md](INTEGRATION_GUIDE.md) for setup instructions.

## Help

```bash
# General help
jira-to-pr --help

# Command-specific help
jira-to-pr start --help
jira-to-pr status --help
```

## Installation

### Option 1: Build from source

```bash
./mvnw package -DskipTests
```

The CLI JAR will be at `target/spring-boot-demo-0.0.1-SNAPSHOT-cli.jar`.

### Option 2: Use the launcher script

```bash
chmod +x jira-to-pr
./jira-to-pr --help
```

The script auto-builds if the JAR is not found.

### Option 3: Install globally (macOS/Linux)

```bash
./mvnw package -DskipTests
sudo cp target/spring-boot-demo-0.0.1-SNAPSHOT-cli.jar /usr/local/lib/jira-to-pr.jar
sudo ln -s /usr/local/lib/jira-to-pr.jar /usr/local/bin/jira-to-pr
```

Then run `java -jar /usr/local/bin/jira-to-pr --help` or create a wrapper script.

## Architecture

```
┌─────────────┐     HTTP/REST      ┌──────────────────┐
│   CLI Tool  │ ◄───────────────► │  Backend Server   │
│  (Picocli)  │                    │  (Spring Boot)    │
└─────────────┘                    └──────────────────┘
                                             │
                                    ┌────────┼────────┐
                                    ▼        ▼        ▼
                               Jira API  GitHub   GitLab
```

The CLI is a lightweight client — all AI agent orchestration happens on the backend server.
