# M3 Terraform Engine

A Spring-based Java library for executing Terraform operations within the Maestro Cloud Management platform.

## Overview

M3 Terraform Engine provides infrastructure-as-code automation by orchestrating Terraform workflows through a message-driven architecture. It supports template management, stack lifecycle operations, and secure variable handling.

## Features

- **Terraform Operations**: Execute `plan`, `apply`, `validate`, and `destroy` commands via task executors
- **Message Queue Integration**: RabbitMQ-based task processing for asynchronous execution
- **Template Management**: Download and manage Terraform templates from multiple sources
- **Git Integration**: Support for GitHub and GitLab repositories (JGit-based)
- **Cloud Storage**: AWS S3 integration for state and template storage
- **Secret Management**: HashiCorp Vault integration for sensitive variables
- **Variable Processing**: Context-aware variable resolution with prefix handlers

## Requirements

- Java 21+
- Spring Boot 3.5+
- Terraform CLI (installed on the execution environment)

## Installation

Add the dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>team.syndicate</groupId>
    <artifactId>m3-terraform-engine</artifactId>
    <version>0.1.23</version>
</dependency>
```

## Configuration

Configure the engine via Spring properties:

```properties
terraform.working.directory=/path/to/working/dir
rabbitmq.terraform.queue=terraform-tasks
rabbitmq.terraform.exchange=terraform-exchange
```

## Architecture

```
┌─────────────────┐     ┌──────────────────┐     ┌─────────────────┐
│   RabbitMQ      │────▶│  Task Executor   │────▶│   Terraform     │
│   (Messages)    │     │  Provider        │     │   CLI           │
└─────────────────┘     └──────────────────┘     └─────────────────┘
                               │
              ┌────────────────┼────────────────┐
              ▼                ▼                ▼
        ┌──────────┐    ┌──────────┐    ┌──────────┐
        │   S3     │    │  Vault   │    │   Git    │
        │ Storage  │    │ Secrets  │    │  Repos   │
        └──────────┘    └──────────┘    └──────────┘
```

## License

This project is part of the Maestro Cloud Control ecosystem.

## Links

- [GitHub Repository](https://github.com/Maestro-Cloud-Control/m3-terraform-engine)
