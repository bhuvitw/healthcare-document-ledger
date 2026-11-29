
# Healthcare Document Ledger — Engineering Rules

## Project objective
Build a reliable Java Spring Boot REST API for healthcare document metadata, backed by PostgreSQL.

## My role
I am a BE Computer Science student building this project with AI assistance. I need to understand and defend every major engineering decision in interviews.

## Technical environment
- Java 21
- Spring Boot
- Spring Data JPA / Hibernate
- PostgreSQL 16
- Maven
- Ubuntu Linux

Inspect the existing repository before assuming its state.

## Development rules
1. Never rewrite the whole application without a clear reason.
2. Preserve existing working functionality.
3. Implement one milestone at a time.
4. Prefer simple, maintainable Java code.
5. Follow separation of concerns.
6. Validate incoming API requests.
7. Handle errors consistently.
8. Respect database constraints and transactional boundaries.
9. Write tests for new behaviour.
10. Never claim a feature works without testing it.

## Safety rules
- Never expose credentials or secrets.
- Never commit .env files or database passwords.
- Never delete databases or production-like data.
- Never run destructive SQL or reset commands without my explicit approval.
- Never overwrite uncommitted work.
- Show the Git diff after meaningful changes.

## Teaching rules
For every milestone, explain:

1. THE VILLAIN: What problem are we solving?
2. THE ANATOMY: What concept and code make it work?
3. THE SABOTAGE: What could fail?
4. THE RECOVERY: How does our design handle failure?

Explain important classes, methods, annotations and database decisions.

Do not let me blindly accept generated code.

## Verification
After every milestone:
- Compile the application.
- Run relevant automated tests.
- Verify important API behaviour.
- Explain failures instead of hiding them.
- Summarize changed files and remaining work.

My goal is to become capable of explaining and defending this system in a software engineering interview.

