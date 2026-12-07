# Spring-Gen CLI

A **Java 25** CLI tool for generating **Spring Boot 4** Maven applications with custom Spring Initializr dependencies and optional enterprise defaults (MySQL + Flyway, JWT Security, OpenAPI/Swagger, Docker, and GitHub Actions CI).

**Documentation:** [https://spring-gen-cli-doc.vercel.app/](https://spring-gen-cli-doc.vercel.app/)

---

## Prerequisites

- **Java 25+** (`java -version`)
- **Docker** *(optional, only needed if using `--docker`)*

---

## Step-by-Step Guide

### Step 1: Download & Install `spring-gen` Globally (One-Time Setup)

**Option A — Using `spring-gen.jar`:**
1. Download `spring-gen.jar` from GitHub Releases (or build it locally with `mvn clean package` to get `target/spring-gen.jar`).
2. Open a terminal in the folder containing `spring-gen.jar` and run:
   ```powershell
   java -jar spring-gen.jar install
   ```
   This installs `spring-gen.jar` and a launcher into `~/.spring-gen/bin` and adds it to your `PATH`.

**Option B — One-Line Terminal Install:**
- **Windows (PowerShell):**
  ```powershell
  irm https://github.com/04Himanshu/spring-gen-cli/releases/latest/download/install.ps1 | iex
  ```
- **macOS / Linux:**
  ```bash
  curl -fsSL https://github.com/04Himanshu/spring-gen-cli/releases/latest/download/install.sh | sh
  ```

> Open a **new terminal** after installing so your updated `PATH` takes effect. Verify with:
> ```powershell
> spring-gen --version
> ```

---

### Step 2: Find Dependency IDs (Optional)

Search available Spring Initializr dependencies right from the terminal:

```powershell
spring-gen deps postgres
spring-gen deps security
spring-gen deps kafka
```

---

### Step 3: Create Your Spring Boot Maven Application

Run `spring-gen create` from **any directory**:

1. **With custom dependencies** (includes `web`, `actuator`, `validation` by default):
   ```powershell
   spring-gen create myapp -d data-jpa,postgresql,lombok
   ```
2. **Minimal project** (only the exact dependencies you specify):
   ```powershell
   spring-gen create myapp -d web,lombok --minimal
   ```
3. **Full enterprise setup** (MySQL + Flyway, JWT Security, OpenAPI/Swagger, Docker, GitHub Actions CI):
   ```powershell
   spring-gen create myapp --mysql --jwt --docker --swagger --ci
   ```
4. **Generate into a specific folder** using `-o` / `--output`:
   ```powershell
   spring-gen create myapp -d web,lombok -o D:\Projects
   ```

---

### Step 4: Run Your Generated Application

Navigate into the generated project and start it using the included Maven Wrapper (no separate Maven install required):

```powershell
cd myapp
./mvnw spring-boot:run
```

If you used `--docker`, you can start the app and MySQL together:

```powershell
cd myapp
docker compose up --build
```

If you used `--swagger`, open Swagger UI at:
- `http://localhost:8080/swagger-ui/index.html`

---

## Useful Commands

| Command | Description |
| :--- | :--- |
| `spring-gen create <name> [options]` | Generate a new Spring Boot 4 Maven project |
| `spring-gen add <deps>` | Add dependencies to an existing Maven project's `pom.xml` |
| `spring-gen deps [keyword]` | List or search Spring Initializr dependency IDs |
| `spring-gen install` | Install `spring-gen.jar` globally into `~/.spring-gen/bin` |
| `spring-gen upgrade` | Update your global `spring-gen.jar` to the latest release |
| `spring-gen create --help` | Show all `create` flags (`-g`, `-j`, `-b`, `-o`, `-d`, `--minimal`, etc.) |

---

## Build from Source (For Contributors)

```powershell
mvn clean package
java -jar target/spring-gen.jar install
```
