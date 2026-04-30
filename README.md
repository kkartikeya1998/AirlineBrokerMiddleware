# Airline Broker Middleware (Distributed Systems Project)

## Overview
This project implements the **backend of a distributed airline booking platform**, developed as part of the course *Distributed Systems (H0N08A)*.

The system acts as a **broker** between users and multiple airline services, enabling customers to:
- Browse available flights
- Select and reserve seats
- Confirm bookings across multiple airlines

It demonstrates key distributed system concepts such as:
- Service-oriented architecture
- Indirect communication
- Fault tolerance
- Distributed transactions
- Cloud-integrated services (via local emulation)

---

## Project Scope

### Core Features
- Integration with external airline APIs (Reliable & Unreliable)
- Flight and seat discovery via REST APIs
- Booking workflow:
  - Quote creation (temporary selection)
  - Booking confirmation (ticket generation)
- Manager endpoints for:
  - Viewing all bookings
  - Identifying best customers

---

## Architecture

The system consists of:

- **(Existing) Frontend**  
  Web interface for customers and managers

- **Backend (this project)**  
  Spring Boot application acting as a booking broker

- **(Existing) External Services**
  - Airline APIs (REST, Hypermedia-driven)
  - Firebase Authentication (emulated)
  - Cloud Pub/Sub (emulated)
  - Cloud Firestore (emulated)

---

## Security

- Authentication via **Firebase Authentication**
- Role-based access control:
  - **Customers** → booking operations
  - **Managers** → analytics endpoints
- Token-based request filtering via Spring Security

---

## Indirect Communication

- Uses **Cloud Pub/Sub (emulator)** to:
  - Decouple booking processing
  - Offload background tasks
- Improves:
  - Scalability
  - Responsiveness

---

## Persistence

- Uses **Cloud Firestore (emulator)** to:
  - Store bookings persistently
  - Replace in-memory storage
- Ensures:
  - Durability
  - Scalability readiness

---

## Fault Tolerance

- Handles failures from the **Unreliable Airline**
- Prevents system-wide crashes due to:
  - External API errors
  - Network instability

---

## ACID Guarantees

Booking confirmation ensures:
- **Atomicity**: all seats booked or none
- **Consistency**: valid system state maintained
- **Isolation**: concurrent operations don’t interfere
- **Durability**: persisted in Firestore

---

## Setting up the project

### 1. Prerequisites
- Java 17
- Maven
- Firebase CLI
- Google Cloud SDK (optional for local emulation)

---

### 2. Start Emulators
```bash
firebase emulators:start --project demo-distributed-systems-kul
```

Access dashboard
```bash
http://localhost:8081
```

### 3. Run Application
```bash
mvn spring-boot:run
```

### $. Access Application
Open
```bash
http://localhost:8080
```
