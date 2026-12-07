# SPICE Platform Services

## Overview
The SPICE Platform Services is a collection of microservices that form the core healthcare management system. It consists of three main services: SPICE Service, Admin Service, and CQL Service, each handling specific aspects of the healthcare platform.

## Project Structure
```
spice-service/
├── admin-service/     # Administrative and management functionality
├── spice-service/     # Core patient and healthcare management
├── cql-service/       # Clinical Quality Language service
├── pom.xml           # Parent POM file
└── .gitignore
```

## Technologies Used
- Java 21
- Spring Boot 3.2.0
- Spring Cloud 2023.0.0
- Maven (Multi-module project)

## Prerequisites
- Java 21 or higher
- Maven 3.6.x or higher
- Access to required databases and services

## Module Descriptions

### SPICE Service
The core service handling patient management, medical assessments, and healthcare workflows. It provides functionality for:
- Patient registration and management
- Medical reviews and assessments
- Prescriptions and lab tests
- Mental health tracking
- Immunization management
- And more healthcare modules

For detailed information, see [SPICE Service README](spice-service/README.md)

### Admin Service
Handles administrative functions including:
- User management
- Role and permission management
- System configuration
- Administrative reporting

### CQL Service
Clinical Quality Language service that:
- Processes clinical quality measures
- Handles healthcare quality reporting
- Manages clinical decision support rules

## Setup & Build Instructions

1. Clone the repository
2. Navigate to the spice-service directory
3. Build all modules:
```bash
mvn clean install
```

To build specific modules:
```bash
mvn clean install -pl <module-name>
```

## Configuration
Each service module has its own configuration requirements. Please refer to the individual service README files for specific configuration details.

## Integration Points
The services integrate with:
- PostgreSQL databases
- Redis cache
- AWS services
- Other microservices in the platform
- External healthcare systems

## Testing
Each service module has its own test suite. To run tests for all modules:
```bash
mvn test
```

## Contributing

Contributions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) first; commits are signed off under the DCO.
1. Follow the existing code style
2. Write unit tests for new features
3. Update documentation as needed
4. Ensure all tests pass before submitting PR
5. Maintain code coverage standards

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
