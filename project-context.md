# BusinessBook Backend - Project Context

## Overview

**BusinessBook** is a cloud-native business directory and management platform built with a fully reactive architecture. The backend provides APIs for managing organizations, agencies, actors (users), and business domains.

## Project Status
- **Phase**: Foundation / Early Development
- **Type**: Brownfield (Existing scaffold with database schema defined)
- **Current Focus**: Implementing core CRUD operations for business entities

## Technology Stack

### Core Framework
- **Java**: 21 LTS (Virtual Threads, Scoped Values)
- **Spring Boot**: 4.0.1 (Reactive)
- **Build Tool**: Gradle 9.x (Groovy DSL)

### Reactive Stack
- **Spring WebFlux**: Non-blocking HTTP handling
- **Project Reactor**: Mono/Flux reactive streams
- **R2DBC**: Reactive database access

### Data Storage
- **PostgreSQL 18.x**: Primary relational database (via R2DBC)
- **Redis 7.4**: Caching and distributed state
- **Elasticsearch 8.15**: Full-text search and indexing

### Messaging
- **Apache Kafka 7.6**: Event streaming (Event-Driven Architecture)
- **Reactor Kafka**: Reactive Kafka integration

### Database Migrations
- **Liquibase**: XML-based schema management
- **Location**: `src/main/resources/db/changelog/`

## Architecture

### Patterns
- **Hexagonal Architecture** (Ports & Adapters)
- **Event-Driven Architecture** (via Kafka)
- **CQRS-Ready** (Separate read/write models possible)
- **Domain-Driven Design** (Bounded contexts by entity)

### Package Structure
```
com.businessbook.backend
├── domain/                 # Core domain entities
│   ├── organization/       # Organization bounded context
│   ├── agency/             # Agency bounded context
│   ├── actor/              # Actor (user) bounded context
│   └── businessdomain/     # Business domain categories
├── application/            # Use cases / application services
├── adapter/
│   ├── in/
│   │   └── web/            # REST Controllers (WebFlux)
│   └── out/
│       ├── persistence/    # R2DBC repositories
│       ├── messaging/      # Kafka producers/consumers
│       ├── cache/          # Redis cache adapters
│       └── search/         # Elasticsearch adapters
└── infrastructure/         # Cross-cutting concerns
```

## Core Domain Entities

### Primary Entities
1. **Organization** - Main business entity (companies)
2. **Agency** - Physical locations/branches of an organization
3. **Actor** - People (users, employees, managers)
4. **BusinessActor** - Business role extension of Actor
5. **BusinessDomain** - Industry/category classification

### Supporting Entities
- **Address** - Polymorphic addresses
- **Contact** - Contact information
- **Certification** - Organization certifications
- **ProposedActivity** - Activities offered by organizations
- **AgencyAffiliation** - Actor-Agency relationships

## Database Schema
- **Location**: `docsBackend/databaseStructure.md`
- **Format**: PlantUML class diagram
- **Entities**: 10+ tables with relationships defined

## Coding Conventions

### Reactive Patterns
```java
// Use Mono for single items
public Mono<Organization> findById(UUID id)

// Use Flux for collections
public Flux<Agency> findByOrganizationId(UUID orgId)

// Chain operations reactively
return repository.findById(id)
    .switchIfEmpty(Mono.error(new NotFoundException()))
    .flatMap(this::enrichWithAgencies);
```

### Entity Mapping
- Use MapStruct for DTO ⟷ Entity mapping
- DTOs for API layer, Entities for persistence
- Use record classes for immutable DTOs

### Error Handling
- Global exception handler with @ControllerAdvice
- Custom domain exceptions
- Proper HTTP status codes

### Testing
- Unit tests with JUnit 5
- Integration tests with @SpringBootTest
- Reactive testing with StepVerifier

## Key Files
- `build.gradle` - Dependencies and build config
- `application.properties` - App configuration
- `db/changelog/` - Liquibase migrations
- `docsBackend/` - Technical documentation

## Docker Services (Development)
| Service | Image | Port |
|---------|-------|------|
| PostgreSQL | postgres:18-alpine | 5432 |
| Redis | redis:7.4-alpine | 6379 |
| Elasticsearch | elasticsearch:8.15.0 | 9200 |
| Kafka | confluentinc/cp-kafka:7.6.0 | 9092 |

## Implementation Priorities
1. ✅ Database schema design (complete)
2. ⏳ Liquibase migrations for schema
3. ⏳ Core entity classes + repositories
4. ⏳ Organization CRUD endpoints
5. ⏳ Agency CRUD endpoints
6. ⏳ Search functionality (Elasticsearch)
7. ⏳ Event publishing (Kafka)

## Notes for AI Agents
- Always use reactive patterns (Mono/Flux)
- Follow hexagonal architecture package structure
- Create tests alongside implementation
- Use Lombok for boilerplate reduction
- Reference databaseStructure.md for entity fields
