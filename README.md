# StaffSync

StaffSync is a full-stack workforce management application with a Spring Boot backend, a React/Vite frontend, Docker-based local development, Kubernetes manifests, and AWS deployment helpers.

## Project Structure

```text
.
├── backend/                 # Spring Boot API
├── frontend/                # React + Vite app
├── docker/                  # Backend/frontend Dockerfiles and nginx config
├── k8s/                     # Kubernetes manifests
├── aws/                     # AWS setup scripts
├── scripts/                 # Database initialization scripts
├── docker-compose.yml       # Local development stack
└── docker-compose.prod.yml  # Production compose configuration
```

## Tech Stack

- Backend: Java 17, Spring Boot 3, Jersey, Spring Security, JPA, Oracle, SQL Server
- Frontend: React 18, Vite, Redux Toolkit, React Router, Axios
- Infrastructure: Docker Compose, Kubernetes, GitHub Actions, AWS ECR/EKS/SES

## Getting Started

1. Copy the environment template and update values as needed:

   ```bash
   cp .env.example .env
   ```

2. Start the local stack:

   ```bash
   docker compose up --build
   ```

3. Open the frontend:

   ```text
   http://localhost:3001
   ```

The backend runs on `http://localhost:8081`.

## Development

Run the frontend directly:

```bash
cd frontend
npm install
npm run dev
```

Run the backend directly:

```bash
cd backend
mvn spring-boot:run
```

## Deployment

The repository includes GitHub Actions CI/CD configuration in `.github/workflows/deploy.yml`, Kubernetes manifests in `k8s/`, and AWS setup scripts in `aws/`.

Before deploying, configure the required GitHub Actions secrets and variables for AWS, ECR, EKS, database credentials, and SES.

## Security Notes

- Do not commit real `.env` files, cloud credentials, private keys, or production secrets.
- Replace all placeholder values before deploying.
- Prefer a managed secrets solution such as AWS Secrets Manager for production Kubernetes deployments.
