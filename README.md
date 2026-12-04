# Spring-Gen CLI

A **Java 25** CLI tool for generating **Spring Boot 4** Maven applications with custom dependencies and optional enterprise defaults (MySQL + Flyway, JWT Security, OpenAPI/Swagger, Docker, and GitHub Actions CI).

## Prerequisites

- **Java 25+** (`java -version`)

## Installation

### Option 1: From `spring-gen.jar` (Recommended)
Download `spring-gen.jar` from GitHub Releases and run:

```powershell
java -jar spring-gen.jar install
```

This installs `spring-gen.jar` and a launcher into `~/.spring-gen/bin` and adds it to your `PATH`.

### Option 2: One-Line Terminal Install
- **Windows (PowerShell):**
  ```powershell
  irm https://github.com/<your-username>/spring-gen/releases/latest/download/install.ps1 | iex
  ```
- **macOS / Linux:**
  ```bash
  curl -fsSL https://github.com/<your-username>/spring-gen/releases/latest/download/install.sh | sh
  ```

## Usage

Open a new terminal in **any directory**:

```powershell
# Create a Spring Boot Maven project with custom dependencies
spring-gen create myapp -d web,data-jpa,postgresql,lombok

# Minimal project (only the dependencies you specify, no default web/actuator/validation)
spring-gen create myapp -d web,lombok --minimal

# Combine custom dependencies with enterprise presets
spring-gen create myapp -d lombok,redis --mysql --jwt --docker --swagger --ci

# Search available Spring Initializr dependencies
spring-gen deps postgres

# Upgrade spring-gen to the latest release
spring-gen upgrade
```

## Build from Source

```powershell
mvn clean package
```
