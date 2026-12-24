# service-health Specification

## Purpose
Let operators and orchestrators check that the service is running.

## Requirements

### Requirement: Health endpoint
The service SHALL expose GET /actuator/health without authentication. When
the service is running and healthy, it SHALL respond 200 with a JSON body
whose "status" field is "UP".

#### Scenario: Healthy service
- **WHEN** a client GETs /actuator/health while the service is running
- **THEN** the response is 200
- **AND** the body contains "status": "UP"
