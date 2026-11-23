# Contributing to This Project

Thank you for your interest in contributing! Please follow these guidelines.

## Coding Standards

### Naming Conventions
- Use camelCase for method and variable names
- Use PascalCase for class names
- Use UPPER_SNAKE_CASE for constants
- Package names should be lowercase, single-word segments

### Formatting Rules
- Use 4-space indentation (no tabs)
- Maximum line length: 120
- Maximum method length: 50 lines
- Maximum class length: 500 lines
- Use blank lines to separate logical blocks

### Import Order
1. Java standard library (java.*, javax.*)
2. Third-party libraries (org.*, com.*)
3. Project-internal imports (dev.manoj.*)

### Banned Patterns
- Do not use `System.out.println` for logging
- Never catch generic `Exception` without re-throwing
- Do not use raw types without generics
- Never use `equals()` with a potentially null left-hand side
- Do not use `Optional` as a field type

## Architecture

### Layer Structure
- Controller layer handles HTTP requests and responses
- Service layer contains business logic
- Repository layer handles data access
- Model layer defines data structures

### Dependencies
- Controllers may depend on Services only
- Services may depend on Repositories and other Services
- Repositories must not depend on Services or Controllers
- Use dependency injection via constructor injection

### Design Patterns
- Use Strategy pattern for interchangeable algorithms
- Use Builder pattern for complex object construction
- Use Repository pattern for data access abstraction

### Security Requirements
- Never log sensitive data (passwords, tokens, PII)
- Validate all user input at the controller layer
- Use parameterized queries to prevent SQL injection

## Testing

### Test Framework
- JUnit 5 for unit tests
- Mockito for mocking dependencies
- Spring Boot Test for integration tests

### Coverage Threshold
- Minimum coverage: 80%
- Target coverage: 90%

### Test Naming Convention
- Unit tests: `MethodName_State_ExpectedBehavior`
- Integration tests: `ClassName_MethodName_Scenario`

### Mock Strategy
- Mock external services (HTTP clients, file systems)
- Use real repositories for integration tests
- Mock AI providers in agent tests

## Code Review

### Review Checklist
- [ ] Code follows naming conventions
- [ ] All new methods have tests
- [ ] No hardcoded credentials or secrets
- [ ] Error handling is comprehensive
- [ ] Logging uses appropriate levels

### Security Checks
- Scan for hardcoded secrets
- Verify input validation
- Check for SQL injection vulnerabilities

### Performance Checks
- No N+1 query patterns
- Proper use of caching where applicable
- Efficient collection operations

## Pull Request Process

### Branch Strategy
- Feature branches: `feature/ticket-id-short-description`
- Bug fix branches: `fix/ticket-id-short-description`
- All branches from `main`

### PR Template
- Link to the Jira ticket
- Describe the changes
- List any breaking changes
- Include test results
