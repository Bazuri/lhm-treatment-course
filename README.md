# LH Medical Company: Treatment Course Management System

Applied Software Engineering (CP6UA19O), Assignment 2, University of West London.

A Java 17 console prototype of the use case **Manage a Treatment Course**, with business rules written in OCL and enforced in code, and a self-contained test suite (79 tests, no external libraries).

## Requirements
JDK 17 or later (`java -version` to check).

## Compile
```
javac -d out src/lhm/model/*.java src/lhm/billing/*.java src/lhm/service/*.java src/lhm/app/*.java test/lhm/*.java
```

## Run the system
```
java -cp out lhm.app.Main
```

## Run the tests
```
java -cp out lhm.AllTests
```
Expected last line: `79 tests run, 79 passed, 0 failed`

## Structure
| Package | Responsibility |
|---|---|
| `lhm.model` | Domain classes and business rules (`TreatmentCourse`, `TreatmentItem`, `Person`) |
| `lhm.billing` | Payment strategies (`SelfPay`, `InsurancePolicy`) |
| `lhm.service` | Use-case service, repository and notifier interfaces |
| `lhm.app` | Console demonstration with seed data |
