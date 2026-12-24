# ApexMicro – Cloud-Native Microservices Banking Demo

ApexMicro is an educational microservices project designed to demonstrate cloud-native application development, containerization, AWS deployment, CI/CD automation, and DevSecOps practices using Spring Boot and Docker.

The project simulates basic banking functionalities through five independent microservices, supported by a unified web interface.

> **Disclaimer:** ApexMicro is a demonstration project for educational purposes. It is not a fully functional banking system and must not be used for real financial transactions or sensitive banking operations.

---

## 1. System Architecture

ApexMicro follows a microservices architecture with one frontend application communicating with five independent backend services through REST APIs.

### Architecture Overview


![ApexMicro Architecture](docs/images/architecture.png)

<!--
```text
                  ┌──────────────────────────────┐
                  │                              │
                  │     ApexMicro Web App        │
                  │                              │
                  │  HTML + CSS + JavaScript     │
                  │         + Bootstrap          │
                  │                              │
                  │ Login | Dashboard | Accounts │
                  │ Notifications | Loans | P2P  │
                  │                              │
                  └──────────────┬───────────────┘
                                 │
                                 ▼
                    REST API Requests with JWT
                                 │
                                 ▼
              ┌────────────────────────────────────┐
              │       Backend Microservices        │
              │                                    │
              │ ┌──────────┐ ┌──────────────────┐  │
              │ │   Auth   │ │   Notification   │  │
              │ │  :8081   │ │      :8082       │  │
              │ └──────────┘ └──────────────────┘  │
              │                                    │
              │ ┌──────────┐ ┌──────────────────┐  │
              │ │  Ledger  │ │    Micro Loan    │  │
              │ │  :8083   │ │      :8084       │  │
              │ └──────────┘ └──────────────────┘  │
              │                                    │
              │ ┌──────────────────────────────┐  │
              │ │        P2P Payment           │  │
              │ │           :8085              │  │
              │ └──────────────────────────────┘  │
              └────────────────┬───────────────────┘
                               │
                               ▼
                   ┌────────────────────────┐
                   │   PostgreSQL / RDS    │
                   │                        │
                   │   Persistent Storage  │
                   └────────────────────────┘
```
-->
### Microservices

| Service | Port | Responsibility |
|---|---:|---|
| Auth Service | 8081 | Authentication, user registration and JWT |
| Outbox Notification Service | 8082 | Notification processing and delivery status |
| Account Ledger Service | 8083 | Account information, balances and transactions |
| Micro Loan Service | 8084 | Loan applications and loan management |
| P2P Payment Service | 8085 | Peer-to-peer payment operations |

Each microservice is independently developed, packaged, containerized and deployed.

### Frontend

The ApexMicro web application provides a simple user interface for demonstrating and interacting with the backend microservices.

**Frontend technologies:**
- HTML5
- CSS3
- JavaScript
- Bootstrap 5

The frontend communicates with the backend microservices through REST APIs using HTTP requests and JWT-based authentication.

--- 

**Want to explore the complete application, including the frontend?**

Visit the frontend repository and clone it:

[**ApexMicro Frontend – GitHub Repository**](https://github.com/Gangula-Sandaru/apex-micro/tree/dev-frontend)

If you want to clone only the frontend-service folder from that branch:

```bash
git clone --filter=blob:none --no-checkout https://github.com/Gangula-Sandaru/apex-micro.git

cd apex-micro

git sparse-checkout init --cone

git sparse-checkout set frontend-service

git checkout dev-frontend
```

---

## 2. How the System Works

The application demonstrates how multiple independent microservices can work together within a single application.

### 2.1 Authentication

1. A user accesses the ApexMicro web application.
2. The user enters their login credentials.
3. The frontend sends an authentication request to the Auth Service.
4. The Auth Service validates the credentials.
5. The Auth Service returns an authentication token (JWT).
6. The frontend stores and uses the token as part of the authentication demonstration.

### 2.2 Accessing Backend Services (Frontend-Based Access Control)

After successful authentication, users can access the frontend application interface and interact with the available microservices.

Examples:

- Account information is retrieved from the Account Ledger Service.
- Notification information is retrieved from the Outbox Notification Service.
- Loan-related information is retrieved from the Micro Loan Service.
- Payment-related information is retrieved from the P2P Payment Service.

**Important design decision:**

Frontend login is implemented to demonstrate client-side access control and route protection. However, backend microservices remain directly accessible through their API endpoints without requiring frontend authentication.

JWT authentication is demonstrated through the login workflow and frontend API requests, but backend API security is not enforced as part of this project's demonstration scope.

> [!CAUTION]
> **Security disclaimer:** This is an intentional design choice for educational and demonstration purposes only. It must not be used as a security model for real-world banking applications or production environments.

### 2.3 Microservice Independence

Each service has its own application logic and can be built and deployed independently.

The services communicate through REST APIs and can be deployed as separate Docker containers.

---

## 3. Technology Stack

| Category | Technologies |
|---|---|
| Backend | Java 21, Spring Boot |
| Frontend | HTML, CSS, JavaScript, Bootstrap |
| API | REST APIs, JSON, JWT |
| Database | PostgreSQL |
| Containerization | Docker, Docker Compose |
| CI/CD | GitHub Actions |
| Cloud Platform | AWS |
| Container Registry | Amazon ECR |
| Deployment | Amazon EC2 |
| Database Hosting | Amazon RDS |
| Code Quality | SonarQube Cloud |
| Test Coverage | JaCoCo |
| Vulnerability Scanning | Trivy |
| Build Automation | Apache Maven |

---

## 4. DevSecOps Pipeline

ApexMicro uses GitHub Actions to automate the build, testing, security scanning, containerization and deployment processes.

### Pipeline Workflow


## **ApexMicro – DevSecOps CI/CD Pipeline**

**Developer Pushes Code**

**GitHub Repository**

**GitHub Actions**

Automated CI/CD workflow

**Build & Testing**

Maven Build

JUnit 5

JaCoCo

**Code Analysis**

SonarQube Cloud – Static Code Analysis & Quality Gate

**Docker Build**

Build Docker Images for Five Microservices

**Security Scanning**

**Trivy OS Scan**

OS vulnerabilities

**Trivy Library Scan**

Java dependencies

**Amazon Elastic Container Registry (ECR)**

Store versioned Docker images

**Amazon EC2**

Deployment environment

**Container Deployment**

Deploy five microservices using Docker

**Health Checking**

Spring Boot Actuator Health Endpoint

**Healthy**

Deployment Success

**Unhealthy**

Automatic Rollback

Note: Your workflow currently pushes images to ECR and deploys to EC2 only for pushes to the main branch. SonarQube quality-gate waiting is currently disabled, and the Trivy library scan is configured not to fail the pipeline.
<!--
```text
          Developer Pushes Code
                    │
                    ▼
             GitHub Repository
                    │
                    ▼
              GitHub Actions
                    │
                    ▼
          ┌─────────────────────┐
          │   Build & Testing   │
          │                     │
          │  Maven Build        │
          │  JUnit 5 Tests      │
          │  JaCoCo Reports     │
          └──────────┬──────────┘
                     │
                     ▼
          ┌─────────────────────┐
          │   Code Analysis     │
          │                     │
          │  SonarQube Cloud    │
          └──────────┬──────────┘
                     │
                     ▼
          ┌─────────────────────┐
          │   Docker Build      │
          │                     │
          │  Build Images       │
          └──────────┬──────────┘
                     │
                     ▼
          ┌─────────────────────┐
          │   Security Scanning │
          │                     │
          │  Trivy OS Scan      │
          │  Trivy Library Scan │
          └──────────┬──────────┘
                     │
                     ▼
             Amazon ECR
                     │
                     ▼
             Amazon EC2
                     │
                     ▼
           Container Deployment
                     │
                     ▼
             Health Checking
                     │
              ┌──────┴──────┐
              │             │
              ▼             ▼
           Healthy       Unhealthy
              │             │
              ▼             ▼
           Success      Auto Rollback
```
-->
### Pipeline Stages

**1. Build and Test**

- Compile Java applications using Maven.
- Execute JUnit 5 test cases.
- Package application JAR files.

**2. Code Quality Analysis**

- Analyze source code using SonarQube Cloud.
- Identify code quality issues and potential bugs.

**3. Docker Image Building**

- Build separate Docker images for each microservice.
- Tag images using the Git commit SHA.

**4. Security Scanning**

- Perform operating system vulnerability scanning using Trivy.
- Perform Java dependency vulnerability scanning using Trivy.

**5. Amazon ECR**

- Authenticate with Amazon ECR.
- Push Docker images to individual service repositories.
- Maintain commit-based image tags and a latest tag.

**6. Amazon EC2 Deployment**

- Connect to the EC2 instance through SSH.
- Pull the latest Docker image from ECR.
- Deploy the updated container.

**7. Health Checks and Automatic Rollback**

- Check application health through Spring Boot Actuator.
- Retain the previous container during deployment.
- Restore the previous version if the new deployment fails its health check.

> The deployment workflow runs on pushes to the main branch. Pull requests run the build, analysis, container build and security scanning stages without deploying to AWS.

---

## 5. AWS Infrastructure

ApexMicro demonstrates the use of AWS infrastructure to host and deploy containerized microservices.

| AWS Service | Purpose |
|---|---|
| Amazon EC2 | Hosts Docker containers |
| Amazon ECR | Stores Docker images |
| Amazon RDS | Hosts PostgreSQL database |
| IAM | Manages AWS permissions |
| Security Groups | Controls network access |

### Deployment Architecture

```text
             GitHub Repository
                     │
                     ▼
              GitHub Actions
                     │
                     ▼
                Amazon ECR
                     │
                     ▼
              Amazon EC2
                     │
          ┌──────────┼──────────┐
          │          │          │
          ▼          ▼          ▼
        Docker     Docker     Docker
        Auth       Ledger     Other
        Services   Services   Services
          │          │          │
          └──────────┼──────────┘
                     │
                     ▼
                Amazon RDS
                 PostgreSQL
```

The actual network configuration, security groups, IAM permissions and database access depend on the deployment environment.

---

## 6. Project Structure

The repository follows a multi-module Maven project structure.

```text
ApexMicro/
│
├── auth-service/
│   ├── src/
│   ├── Dockerfile
│   └── pom.xml
│
├── outbox-notification-service/
│   ├── src/
│   ├── Dockerfile
│   └── pom.xml
│
├── account-ledger-service/
│   ├── src/
│   ├── Dockerfile
│   └── pom.xml
│
├── micro-loan-service/
│   ├── src/
│   ├── Dockerfile
│   └── pom.xml
│
├── p2p-payment-service/
│   ├── src/
│   ├── Dockerfile
│   └── pom.xml
│
├── docker-compose.yml
├── pom.xml
│
└── .github/
    └── workflows/
        └── devsecops.yml
```

---

## 7. Prerequisites

Before installing ApexMicro, make sure the following tools are available:

- Java Development Kit (JDK) 21
- Apache Maven 3.9+
- Docker Desktop
- Git
- A code editor such as IntelliJ IDEA or VS Code

For AWS deployment, you will additionally need:

- An AWS account
- An Amazon EC2 instance
- An Amazon ECR repository for each service
- An Amazon RDS PostgreSQL instance
- Appropriate IAM permissions and security groups

---

## 8. Installation and Local Setup

Follow these steps to run ApexMicro on your local machine.

### Step 1: Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/ApexMicro.git
```

Navigate to the project directory:

```bash
cd ApexMicro
```

### Step 2: Configure Environment Variables

Configure the database connection details and other required application settings.

For example:

```properties
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/apex
SPRING_DATASOURCE_USERNAME=your_username
SPRING_DATASOURCE_PASSWORD=your_password
```

Use the actual environment variables and configuration keys required by each microservice.

**Important:** Never commit database passwords, AWS credentials, private keys or other secrets to GitHub.

### Step 3: Build the Project

Build all Maven modules from the repository root:

```bash
mvn clean install -DskipTests
```

To build and execute tests:

```bash
mvn clean verify
```

### Step 4: Start the Database

If your repository includes a Docker Compose configuration for PostgreSQL, start it using:

```bash
docker compose up -d postgres
```

If the database service has a different Compose name, use that service name instead.

Alternatively, configure an existing local PostgreSQL database.

### Step 5: Run the Microservices

Start each service using Maven.

Auth Service:

```bash
cd auth-service
mvn spring-boot:run
```

Notification Service:

```bash
cd outbox-notification-service
mvn spring-boot:run
```

Account Ledger Service:

```bash
cd account-ledger-service
mvn spring-boot:run
```

Micro Loan Service:

```bash
cd micro-loan-service
mvn spring-boot:run
```

P2P Payment Service:

```bash
cd p2p-payment-service
mvn spring-boot:run
```

Run each service in a separate terminal, or configure your IDE to launch them independently.

Ensure each service has the correct database configuration and port.

### Step 6: Access the Application

Once the services are running, access their configured API endpoints.

| Service | Local URL |
|---|---|
| Auth | http://localhost:8081 |
| Notification | http://localhost:8082 |
| Ledger | http://localhost:8083 |
| Micro Loan | http://localhost:8084 |
| P2P Payment | http://localhost:8085 |

If the frontend is configured, open its local URL and use the login page to explore the demonstration application.

The exact API endpoints depend on the controllers implemented in each service.

---

## 9. Running with Docker

ApexMicro supports Docker-based deployment.

Build the application JAR files first:

```bash
mvn clean package -DskipTests
```

Build individual Docker images from the repository root:

```bash
docker build -f auth-service/Dockerfile \
  -t apex-micro/auth-service:latest .
```

```bash
docker build -f outbox-notification-service/Dockerfile \
  -t apex-micro/outbox-notification-service:latest .
```

```bash
docker build -f account-ledger-service/Dockerfile \
  -t apex-micro/account-ledger-service:latest .
```

```bash
docker build -f micro-loan-service/Dockerfile \
  -t apex-micro/micro-loan-service:latest .
```

```bash
docker build -f p2p-payment-service/Dockerfile \
  -t apex-micro/p2p-payment-service:latest .
```

Check available Docker images:

```bash
docker images
```

Start containers using Docker Compose if the Compose configuration is available and correctly configured:

```bash
docker compose up -d
```

Check running containers:

```bash
docker ps
```

---

## 10. GitHub Actions Configuration

ApexMicro uses GitHub Actions to automate the CI/CD pipeline and AWS deployment process.

To configure the pipeline, add the following repository secrets.

### 10.1 Required GitHub Repository Secrets

Navigate to:

**GitHub Repository → Settings → Secrets and variables → Actions → Repository secrets**

Add the following secrets:

| Secret Name | Description |
|---|---|
| `AWS_MP_ACCESS_KEY` | AWS IAM access key ID |
| `AWS_MP_SECRET_KEY` | AWS IAM secret access key |
| `AWS_REGION` | AWS deployment region (e.g., `ap-southeast-2`) |
| `EC2_HOST` | Public IP address or hostname of the EC2 instance |
| `EC2_SSH_KEY` | EC2 SSH private key for deployment |
| `RDS_JDBC_URL` | PostgreSQL JDBC connection URL |
| `RDS_PASSWORD` | PostgreSQL database password |
| `RDS_USERNAME` | PostgreSQL database username |
| `SONAR_MP_ACCESS_TOKEN` | SonarQube Cloud authentication token |
| `SONAR_MP_PROJECT_KEY` | SonarQube Cloud project key |
| `SONAR_ORG_KEY` | SonarQube Cloud organization key |

**Important:** All values must be configured in GitHub Actions Secrets. Never expose AWS credentials, SSH private keys, database passwords or SonarQube tokens in source code or public configuration files.

### 10.2 Pipeline Execution

Once the required secrets are configured:

1. Push code changes to the `main` branch.
2. GitHub Actions automatically triggers the DevSecOps workflow.
3. Maven builds and tests the microservices.
4. SonarQube Cloud performs source code analysis.
5. Docker images are built for each microservice.
6. Trivy performs container and dependency vulnerability scans.
7. Docker images are pushed to Amazon ECR.
8. The updated containers are deployed to Amazon EC2.
9. Application health checks verify successful deployment.
10. Automatic rollback restores the previous container if deployment fails.

### 10.3 Deployment Configuration

The pipeline uses the following AWS configuration:

| Configuration | Value |
|---|---|
| AWS Region | `ap-southeast-2` |
| Deployment Platform | Amazon EC2 |
| Container Registry | Amazon ECR |
| Database | Amazon RDS PostgreSQL |
| Deployment Method | SSH + Docker |
| CI/CD Platform | GitHub Actions |

The AWS region configured in the workflow should match the region containing the ECR repositories and other required AWS resources. 
---
## 11. Monitoring and Health Checks

Spring Boot Actuator is used to expose application health information.

Example health-check URLs:

```text
http://localhost:8081/actuator/health
http://localhost:8082/actuator/health
http://localhost:8083/actuator/health
http://localhost:8084/actuator/health
http://localhost:8085/actuator/health
```

For AWS deployment, replace localhost with the appropriate host and port, subject to the network access configuration.

---

## 12. Learning Objectives

This project demonstrates practical concepts in:

- Microservices architecture
- Spring Boot application development
- REST API development and integration
- JWT-based authentication
- PostgreSQL database integration
- Docker image creation and containerization
- Docker Compose orchestration
- GitHub Actions CI/CD automation
- AWS EC2 deployment
- Amazon ECR container management
- Amazon RDS database hosting
- SonarQube code quality analysis
- JaCoCo test coverage reporting
- Trivy vulnerability scanning
- Automated deployment health checks
- Container rollback strategies

---

## 13. Project Limitations

ApexMicro is intentionally designed as a simplified demonstration project.

It does not aim to implement the complete functionality, security controls, regulatory requirements or operational reliability of a real banking platform.

Some functionalities may be simplified, simulated or limited to demonstrating API integration and cloud deployment.

The project should not be used to store real customer information, process actual financial transactions or handle production banking operations.

---

## 14. Future Improvements

Potential improvements include:

- API Gateway integration
- Centralized frontend improvements
- Centralized logging and monitoring
- Distributed tracing
- Message broker integration
- Kubernetes deployment
- Infrastructure as Code using Terraform
- Automated integration testing
- Enhanced security testing

---

## 15. License

This project is intended for educational and demonstration purposes.

Add an appropriate open-source license to the repository if you intend to distribute the source code under specific reuse terms.

---

**ApexMicro – Demonstrating Microservices, DevSecOps and AWS Cloud Deployment.**
