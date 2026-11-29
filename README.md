RideFlow 🚗
<p align="center">
  <b>An event-driven, microservices-based ride-hailing backend built with Spring Boot.</b>
</p><p align="center">
  <i>Ride requests • Driver discovery • Dispatch • Geospatial location • Real-time updates</i>
</p>

---

## Architecture

RideFlow is designed around independently deployable services, asynchronous ride-request processing, geospatial driver discovery, and real-time ride updates.

> **Note:** Confirm communication paths against the actual code before treating every connection in this diagram as implemented.

```mermaid
flowchart TB
    Client["React Client"]

    subgraph Services["RideFlow Microservices"]
        Ride["Ride Service<br/>Spring Boot • 8081"]
        Driver["Driver Service<br/>Spring Boot • 8082"]
        Dispatch["Dispatch Service<br/>Spring Boot • 8083"]
    end

    Kafka[("Apache Kafka<br/>ride-requests")]
    Redis[("Redis GEO<br/>Driver location index")]

    RideDB[("PostgreSQL<br/>Ride DB")]
    DriverDB[("PostgreSQL<br/>Driver DB")]
    DispatchDB[("PostgreSQL<br/>Dispatch DB")]

    subgraph Observability["Monitoring & Performance"]
        Actuator["Spring Boot Actuator"]
        Micrometer["Micrometer"]
        Prometheus[("Prometheus")]
        Grafana["Grafana"]
        K6["k6 Load Testing"]
    end

    Client -->|"Ride API • HTTP"| Ride
    Client -.->|"Real-time updates • WebSocket"| Ride

    Ride -->|"Persist ride"| RideDB
    Ride -->|"Ride request event"| Kafka
    Kafka -->|"Consume event"| Dispatch

    Dispatch -->|"Geospatial lookup"| Redis
    Driver -->|"Location updates"| Redis
    Driver -->|"Persist driver"| DriverDB
    Dispatch -->|"Persist dispatch"| DispatchDB

    Ride <-->|"HTTP / OpenFeign"| Driver
    Dispatch <-->|"HTTP / OpenFeign"| Driver

    Ride -.-> Actuator
    Driver -.-> Actuator
    Dispatch -.-> Actuator
    Actuator --> Micrometer
    Micrometer --> Prometheus
    Prometheus --> Grafana
    K6 -.->|"Performance tests"| Services
```

### Architecture components

| Component | Responsibility |
|---|---|
| **Ride Service** | Ride creation, lifecycle management and ride persistence |
| **Driver Service** | Driver information, availability and location updates |
| **Dispatch Service** | Driver discovery, matching and dispatch workflow |
| **Kafka** | Asynchronous communication for ride-request processing |
| **Redis GEO** | Geospatial indexing and nearby-driver discovery |
| **PostgreSQL** | Persistent storage for service-specific data |
| **WebSocket** | Real-time communication for relevant ride/location updates |
| **OpenFeign / HTTP** | Synchronous service-to-service communication |
| **Actuator & Micrometer** | Application metrics and health monitoring |
| **Prometheus** | Metrics collection |
| **Grafana** | Metrics visualization |
| **k6** | Load and performance testing |

---

## Ride Request Flow

```mermaid
sequenceDiagram
    participant U as Client
    participant R as Ride Service
    participant RDB as Ride PostgreSQL
    participant K as Kafka
    participant D as Dispatch Service
    participant G as Redis GEO
    participant Dr as Driver Service

    U->>R: Request a ride
    R->>RDB: Persist ride
    R->>K: Publish ride-request event
    K->>D: Consume ride-request event
    D->>G: Find nearby drivers
    G-->>D: Nearby driver candidates
    D->>Dr: Driver-related operations (as implemented)
```

## Real-time Location Flow

Driver GPS updates are handled through the Driver Service and the location infrastructure. Redis GEO supports location-based lookup, while relevant real-time updates can be delivered to the client through the project's WebSocket implementation.

```mermaid
flowchart LR
    GPS["Driver GPS"] --> Driver["Driver Service"]
    Driver --> Redis["Redis GEO"]
    Driver -.-> WS["WebSocket"]
    WS -.-> Client["Client Map"]
```

---

## Tech Stack

### Backend
- Java
- Spring Boot
- Spring Data JPA
- Spring Web
- OpenFeign

### Messaging & Geospatial
- Apache Kafka
- Redis GEO

### Database
- PostgreSQL

### Monitoring & Testing
- Spring Boot Actuator
- Micrometer
- Prometheus
- Grafana
- k6

### Frontend
- React *(client integration / visualization, depending on the current frontend implementation)*

---

## Services

| Service | Port | Role |
|---|---:|---|
| Ride Service | `8081` | Ride API and lifecycle |
| Driver Service | `8082` | Driver and location management |
| Dispatch Service | `8083` | Driver discovery and dispatch |

---

## Observability

RideFlow uses Spring Boot Actuator and Micrometer metrics integration to expose application metrics.

Prometheus collects metrics, Grafana visualizes them, and k6 can be used to run performance tests.

Example metrics endpoints:

```text
http://localhost:8081/actuator/prometheus
http://localhost:8082/actuator/prometheus
http://localhost:8083/actuator/prometheus
```

---

## Running Locally

> These are general startup steps. Follow the project's actual Docker Compose file and environment configuration.

1. Start infrastructure dependencies (PostgreSQL, Redis and Kafka).
2. Configure database credentials and service environment variables.
3. Start Driver Service.
4. Start Dispatch Service.
5. Start Ride Service.
6. Verify service health endpoints.

---

## Project Goals

- Build a distributed backend using microservices.
- Use asynchronous messaging for ride-request processing.
- Support geospatial driver discovery.
- Manage ride and dispatch workflows.
- Integrate real-time updates.
- Monitor services with metrics.
- Validate performance through load testing.

---

## Architecture Visualization

For an animated architecture walkthrough, add a GIF to the repository, for example:

`docs/images/rideflow-architecture.gif`

Embed it using:

```html
<p align="center">
  <img src="docs/images/rideflow-architecture.gif" alt="RideFlow animated architecture" width="100%">
</p>
```

The Mermaid diagrams above provide a static GitHub-rendered fallback.

---

## License

Add your project's license here.
