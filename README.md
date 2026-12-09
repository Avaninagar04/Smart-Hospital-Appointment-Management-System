# Smart Hospital Appointment Management System

Console-based Core Java application (Java 17+) for managing doctors, patients and appointments.

## Run
```
javac HospitalApp.java
java HospitalApp
```

## Features
- Module 1: list doctors (all / fee > 600 / sorted by fee), search by specialization, search patient by ID
- Module 2: book (auto fee, duplicate slot prevention), search, list, cancel, today's appointments
- Module 3: dynamic report (totals, revenue, busiest doctor, doctor-wise grouping) and async report

## Java concepts used
Records, sealed interface + pattern matching, switch expressions, Optional, LocalDate/LocalTime,
Predicate/Function/Consumer/Supplier, method references, Streams & Collectors, Callable/Future,
ExecutorService, CompletableFuture (thenApply/thenAccept), text blocks, var, List.of/Map.of.

## Predefined patients
201 Rahul, 202 Anita, 203 Suresh, 204 Meera, 205 Vikram