# Markdown-First Customization Guide

The Jira-to-PR framework is **Markdown-first**. This means your project's existing documentation files — `CONTRIBUTING.md`, `CODING_STANDARDS.md`, `ARCHITECTURE.md`, and similar — are the **primary source** of customization rules for the AI agents.

**No YAML config file is required.** If your team already documents its coding standards, architecture decisions, and contribution guidelines in Markdown, the framework reads and applies those rules automatically.

## Why Markdown-First?

| Approach | Effort | Maintenance | Developer Experience |
|----------|--------|-------------|---------------------|
| **Markdown docs** | Zero — you already write them | Low — part of normal documentation | Universal — every developer reads Markdown |
| YAML config | High — learn a new schema | High — keep in sync with code | Config fatigue — another file to maintain |

Teams already write `CONTRIBUTING.md` files. Forcing them to also write `.jira-to-pr.yml` is pure duplication — translating human-readable docs into a config format with zero new value.

## How It Works

When you start a workflow with `--repo /path/to/your/project`, the framework:

1. **Auto-detects** rules from `pom.xml`, `package.json`, `.editorconfig`, `checkstyle.xml`, etc.
2. **Parses** your Markdown documentation files for coding standards, architecture rules, test config, and code review guidelines
3. **Checks** for `.jira-to-pr.yml` (optional, for advanced overrides)
4. **Merges** all sources — **Markdown rules override YAML**

## Supported Markdown Files

The framework searches for these files in your repo root, `.github/`, and `docs/` directories:

| File | What It Extracts |
|------|-----------------|
| `CONTRIBUTING.md` | Coding standards, architecture, testing, code review, PR process |
| `CODING_STANDARDS.md` | Naming conventions, formatting rules, banned patterns |
| `ARCHITECTURE.md` | Layer structure, design patterns, dependency rules |
| `DEVELOPMENT.md` | Setup instructions, tech stack, framework conventions |
| `CODE_REVIEW.md` | Review checklist, focus areas, security checks |
| `TESTING.md` | Test strategy, coverage thresholds, test frameworks |
| `README.md` | Project description, tech stack hints |
| `.github/PULL_REQUEST_TEMPLATE.md` | PR template, branch strategy |

## Example: CONTRIBUTING.md

A typical `CONTRIBUTING.md` file is all the framework needs:

```markdown
# Contributing to Payment Service

## Coding Standards

- Use 4-space indentation, no tabs
- Max line length: 120 characters
- Max method length: 50 lines
- Never use `System.out.println` or `e.printStackTrace()`
- All public methods must have Javadoc

## Architecture

- Layer structure: Controller → Service → Repository → Entity
- No circular dependencies between layers
- Use DTOs for all API endpoints, never expose entities directly
- Spring Boot 3.x with Java 21, Spring Data JPA

## Testing

- Framework: JUnit 5 with Mockito
- Coverage threshold: 90%
- Use Arrange-Act-Assert pattern
- Name tests: `shouldReturnOrderWhenIdIsValid()`

## Code Review

- Focus on business logic correctness and error handling
- Check for N+1 query problems
- Verify all new methods have tests
- Security: no SQL injection, no hardcoded credentials
```

**That's it.** No separate YAML file needed. The framework extracts all these rules and injects them into every AI agent's prompts.

## When to Use YAML

The `.jira-to-pr.yml` file is **optional** and serves only as an advanced override for things Markdown can't express well:

- **Agent-specific prompt overrides** — fine-tune individual agent behavior
- **Exception rules** — define exceptions for specific files or packages
- **Precise numeric thresholds** — exact values for coverage, confidence scores

```yaml
# .jira-to-pr.yml — Advanced overrides only
promptOverrides:
  planner: |
    Always consider database migration impact and API versioning.
  codeReviewer: |
    Focus on thread safety and proper Optional usage.

exceptionRules:
  - rule: "Legacy code may use older patterns"
    reason: "Migration in progress"
    affectedPackages:
      - "com.example.legacy"
```

**Markdown rules override YAML.** If your `CONTRIBUTING.md` says "max line length: 120" and your YAML says `maxLineLength: 100`, the Markdown value (120) wins.

## Priority Order

Customization sources are merged from lowest to highest priority:

| Priority | Source | Description |
|----------|--------|-------------|
| 1 (Highest) | CLI Wizard | Interactive `jira-to-pr init` answers |
| **2** | **Markdown Files** | **CONTRIBUTING.md, CODING_STANDARDS.md, etc.** |
| 3 | YAML File | `.jira-to-pr.yml` for advanced overrides |
| 4 | Remote Config | Centralized config from HTTP/Confluence |
| 5 | AI Generated | AI-scanned repo suggestions |
| 6 (Lowest) | Auto-Detected | Inferred from pom.xml, package.json, etc. |

## Verifying Your Markdown Rules

Use the CLI to see what rules the framework extracts from your Markdown files:

```bash
jira-to-pr markdown --repo /path/to/your/project
```

This displays all extracted rules in a formatted view. Add `--raw` for JSON output.

## Migration from YAML-Only

If you currently use `.jira-to-pr.yml` exclusively:

1. Move your coding standards, architecture rules, and test config into `CONTRIBUTING.md` or `CODING_STANDARDS.md`
2. Keep `.jira-to-pr.yml` only for prompt overrides and exception rules
3. Run `jira-to-pr markdown --repo /path/to/your/project` to verify extraction
4. Your Markdown rules will now take priority over the remaining YAML

## Tips

1. **Write for humans first** — the framework parses your docs, but humans read them too
2. **Use clear headings** — `## Coding Standards`, `## Architecture`, `## Testing` help the parser
3. **Be specific** — "max line length: 120" is better than "keep lines short"
4. **Use lists** — bullet points are easier to parse than paragraphs
5. **Keep it in one place** — a single `CONTRIBUTING.md` is better than scattered docs
