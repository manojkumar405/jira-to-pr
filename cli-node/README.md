# Jira-to-PR CLI (Node.js)

A TypeScript/Node.js command-line client for the **Jira-to-PR Agent Orchestration Framework** backend.

This CLI communicates with the Spring Boot backend via REST API to manage AI-driven development workflows — from Jira ticket research to PR creation.

## Prerequisites

- **Node.js** 18 or later
- **npm** (comes with Node.js)
- A running Jira-to-PR backend server (default: `http://localhost:8080`)

## Quick Start

```bash
# 1. Install dependencies
cd cli-node
npm install

# 2. Build the TypeScript project
npm run build

# 3. Run the CLI
node dist/index.js --help
```

### Global Installation (Optional)

```bash
npm install
npm run build
sudo npm link
```

After linking, use `jira-to-pr` from anywhere:

```bash
jira-to-pr --help
```

## Commands

| Command | Description |
|---------|-------------|
| `start` | Start a new workflow for a Jira ticket |
| `status` | Check the status of a workflow |
| `list` | List all workflows |
| `plan` | View the generated plan in HTML |
| `approve` | Approve a workflow past a human gate |
| `cancel` | Cancel a running workflow |
| `watch` | Watch workflow progress in real-time |

## Usage Examples

### Start a Workflow

```bash
# Basic — start a workflow for a Jira ticket
node dist/index.js start --ticket PROJ-123

# Specify platform
node dist/index.js start --ticket PROJ-123 --platform GITLAB

# Start and watch progress
node dist/index.js start --ticket PROJ-123 --watch
```

### Check Status

```bash
node dist/index.js status --id <workflow-uuid>
```

### List All Workflows

```bash
# Formatted table
node dist/index.js list

# Raw JSON
node dist/index.js list --raw
```

### View Plan in Browser

```bash
# Save and open in browser
node dist/index.js plan --id <workflow-uuid>

# Save to a specific file
node dist/index.js plan --id <workflow-uuid> --output my-plan.html

# Save without opening browser
node dist/index.js plan --id <workflow-uuid> --output my-plan.html --no-browser
```

### Approve a Workflow

```bash
node dist/index.js approve --id <workflow-uuid>
```

### Cancel a Workflow

```bash
node dist/index.js cancel --id <workflow-uuid>
```

### Watch Progress

```bash
# Default 3-second polling
node dist/index.js watch --id <workflow-uuid>

# Custom polling interval (5 seconds)
node dist/index.js watch --id <workflow-uuid> --delay 5
```

## Options

All commands support:

| Option | Description | Default |
|--------|-------------|---------|
| `-s, --server <url>` | Backend server URL | `http://localhost:8080` |
| `-h, --help` | Show help | — |

## Typical Workflow

```bash
# 1. Start a workflow and watch it
node dist/index.js start --ticket PROJ-123 --watch

# 2. When it pauses for approval, review the plan
node dist/index.js plan --id <workflow-uuid>

# 3. Approve to continue
node dist/index.js approve --id <workflow-uuid>

# 4. Resume watching
node dist/index.js watch --id <workflow-uuid>

# 5. Check final status
node dist/index.js status --id <workflow-uuid>
```

## Development

```bash
# Install dependencies
npm install

# Build TypeScript
npm run build

# Run directly with tsx (no build needed)
npm run dev -- start --ticket PROJ-123
```

## Project Structure

```
cli-node/
├── src/
│   ├── index.ts          # CLI entry point
│   ├── client.ts         # REST client
│   └── commands/
│       ├── start.ts      # Start workflow
│       ├── status.ts     # Check status
│       ├── list.ts       # List workflows
│       ├── plan.ts       # View plan HTML
│       ├── approve.ts    # Approve workflow
│       ├── cancel.ts     # Cancel workflow
│       └── watch.ts      # Watch progress
├── package.json
├── tsconfig.json
└── README.md
```

## Differences from the Java CLI

| Feature | Java CLI (Picocli) | Node.js CLI (Commander) |
|---------|-------------------|------------------------|
| Runtime | JVM required | Node.js 18+ |
| Packaging | Fat JAR | npm package |
| HTTP | `HttpURLConnection` | Native `fetch()` |
| Colors | Manual ANSI codes | [chalk](https://github.com/chalk/chalk) |
| JSON | Manual parsing | `JSON.parse()` |
| Install | Build with Maven | `npm install` |

## License

MIT
