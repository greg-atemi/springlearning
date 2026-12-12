# DevOps Assignment documentation

## Task 1: Version Control System
For version control, I used git. The code is stored at GitHub

For branching, I used gitflow branching strategy. This included the following branches
- **Main branch** - This is the production branch
- **Develop branch** - This is the dev branch which accumulates approved changes from issue branches
- **Issue branches** - These are short-lived branches created to solve specific issues raised from projects window

## Task 2: Containerization with Docker
My application has the following tiers

- Frontend layer
- Backend layer
- Database layer

### Frontend layer
The Frontend layer is a React JS based application. The application is Dockerized and runs inside an Nginx container. It's code is available on the following repository. [https://github.com/greg-atemi/ecommerce-frontend](https://github.com/greg-atemi/ecommerce-frontend)

The Frontend is running on the following URL: [http://35.205.161.233:8000/](http://35.205.161.233:8000/)

The application's Dockerfile is as shown below:

```dockerfile
# --- Stage 1: Build ---
FROM node:22-alpine AS builder

WORKDIR /app

COPY package.json package-lock.json* ./
RUN npm ci

COPY . .
RUN npx vite build

# --- Stage 2: Serve ---
FROM nginx:1.27-alpine AS runtime

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist /usr/share/nginx/html
COPY docker-entrypoint.sh /docker-entrypoint.sh

RUN chmod +x /docker-entrypoint.sh

EXPOSE 80

ENTRYPOINT ["/docker-entrypoint.sh"]
```
Application homepage
![img_3.png](img_3.png)

Application login page
![img_4.png](img_4.png)

### Backend layer
The Backend layer is a Java Springboot based application. The application is Dockerized and runs inside an Eclipse JRE alpine container. It's code is available on the following repository. [https://github.com/greg-atemi/springlearning](https://github.com/greg-atemi/springlearning)

The Backend is running on the following URL: [http://35.205.161.233:8088/](http://35.205.161.233:8088/)

The application's Dockerfile is as shown below:

```dockerfile
# Use an OpenJDK 17 image as a base
FROM maven:3.9.6-eclipse-temurin-21 AS builder

# Set the working directory in the container
WORKDIR /app

# Copy the Maven project file (pom.xml) first to leverage caching
COPY pom.xml .

# Download and cache dependencies (skip tests)
RUN mvn dependency:go-offline -DskipTests -B

# Copy the application source code
COPY src ./src

# Build the application, skip both unit and integration tests
RUN mvn package -DskipTests -Dmaven.test.skip=true

# Use a lightweight base image for the runtime environment
FROM eclipse-temurin:21-jre-alpine

# Set the working directory in the container
WORKDIR /app

# Copy the built .jar file from the builder stage
COPY --from=builder /app/target/*.jar app/app.jar

# Expose the port your application runs on
EXPOSE 8080

# Command to run the application
ENTRYPOINT ["java", "-jar", "app/app.jar"]
```

### Database layer
The Database layer is PostgresQL Relational database. The DB can be dockerized or deployed as bare metal. For this deployment, the database is non-dockerized

## Task 3: Cloud infrastructure
The cloud platform used here is Google Cloud Platform. It consists of 2 VMs:

- Application VM
- Database VM

![img_2.png](img_2.png)

### OS

The OS for both VMs is Ubuntu 24

Both VMs are accessible via SSH, however, due to security reasons, the SSH port is not open to the internet. The connection must be routed through GCP tunnel

### Firewall rules

The security groups include the following:

**Database VM**

- Rule 1: Allow internal VPC traffic to and from Application VM
- Rule 2: Deny all external traffic

**Application VM**

- Rule 1: Allow internal VPC traffic to and from Application VM
- Rule 2: Allow port 8088 for backend API calls
- Rule 2: Allow port 3000 for backend Grafana interface
- Rule 2: Allow port 8008 for frontend application
- Rule 2: Deny all external traffic

### IP configuration
The Database VM has no public IP
- Private IP - 10.0.0.2

The Application VM has both public IP and private IP
- Private IP - 10.0.0.3
- Public IP (Static) - 35.205.161.233

### Webserver configuration
From the Frontend application above, the application already runs inside a web server (Nginx)

## Task 4: Cloud storage and networking
On this section, I created a bucket in GCP
I uploaded 3 images inside the bucket, the images have this kind of URLs
- Public pre-authenticated URLs

The pre-authenticated URLs are preferred because they prevent unauthorized access from an open public URL

![img_5.png](img_5.png)

## Task 5: Infrastructure as code (IaC)
Terraform was the tool of choice for IaC configuration. It was used in conjunction with Ansible. IaC configurations are located within the iac directory on the project root

**AI disclaimer**: For this section AI assistance was used in troubleshooting the terraform and ansible syntax issues during setup

## Task 6: CI/CD pipeline with cloud integration
CICD is embedded inside the project workflow. It works seamlessly with the gitflow branching strategy explained in Task 1

The project has the following pipelines

### Backend pipeline

The backend's pipeline is located at ~/.github/workflows/cicd.yaml

It has the following sections

**Pre-merge pipeline**

This pipeline is triggered once a Pull request has been created from develop to main. This pipeline includes the following jobs:

- Java build and test

**Post-merge pipeline**

This pipeline is triggered once a Pull request from develop to main has been merged . This pipeline includes the following jobs:

- Docker publish
- Deploy

The deployment is linked to the VM via gcloud and iam provisioners

### Frontend pipeline

The frontend's pipeline is located at ~/.github/workflows/cicd.yaml. On this repo [https://github.com/greg-atemi/ecommerce-frontend](https://github.com/greg-atemi/ecommerce-frontend)

It has the following sections

**Post-merge pipeline**

This pipeline is triggered once a Pull request from develop to main has been merged . This pipeline includes the following jobs:

- Docker publish
- Deploy

The deployment is linked to the VM via gcloud and iam provisioners

## Task 7: Site reliability engineering (SRE)
This includes monitoring and logging. The preferred tools here were

- **Grafana** - For visualization
- **Prometheus** - TSDB for metric aggregation
- **Node Exporter** - For metric scraping at VM level
- **Promtail** - For log scraping
- **Loki** - For log aggregation

The Grafana dashboard also includes a VM metrics dashboard and a Logging dashboard

**Metrics dashboard**

![img.png](img.png)

**Logs dashboard**

![img_1.png](img_1.png)

To log in, user the following credentials:
- Username: john.doe
- Password john.doe
- URL: http://35.205.161.233:3000/

### Incident response procedures

#### Alert: High CPU or Memory Usage

**Severity:** Critical at > 80%
**Meaning:** CPU or Memory on an instance VM has been above 80% for 5+ minutes.

#### Triage steps
1. Open the Grafana dashboard and check which VM and since when
2. SSH in and run `top` to diagnose the process causing high CPU usage issue. At container level run 'docker stats'
3. SSH in and run `free -h` for High RAM usage issue. At container level run 'docker stats'
4. Check for a recent deployment or traffic spike

#### Common causes and fixes
- Runaway process: restart the service (`systemctl restart <svc>`)
- Traffic spike: scale out or enable rate limiting
- Bad deployment: a container is in a state of constant restart loop

## Task 8: Linux virtualization and hypervisor

For this task, I preferred to use Oracle Virtual box. Inside the hypervisor, I set up an Ubuntu VM.
The VM has SSH port open for local sessions

The VM has the following resources:
- **RAM** 2GB
- **CPU** 2vCPUs
- **Storage** 50GB