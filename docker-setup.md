# Docker Setup for Digital Wallet Application

This document provides instructions for running the Digital Wallet application using Docker Compose.

## Prerequisites

- Docker and Docker Compose installed
- At least 2GB of available memory for the containers

## Files Created

- `Dockerfile` - Multi-stage build configuration for the Spring Boot application
- `docker-compose.yml` - Service orchestration with Redis
- `.dockerignore` - Optimizes Docker build context

## Services

### Application (`app`)
- **Port**: 8080
- **Image**: Built from local Dockerfile
- **Dependencies**: Redis service
- **Features**:
  - Health check endpoint at `/actuator/health`
  - H2 in-memory database
  - Redis caching enabled
  - Non-root user for security

### Redis (`redis`)
- **Port**: 6379
- **Image**: redis:7.2-alpine
- **Features**:
  - Data persistence with AOF
  - Health check
  - Persistent volume for data

## Usage Commands

### Build and Start All Services
```bash
docker-compose up --build
```

### Start Services (Background)
```bash
docker-compose up -d
```

### View Logs
```bash
# All services
docker-compose logs -f

# Specific service
docker-compose logs -f app
docker-compose logs -f redis
```

### Stop Services
```bash
docker-compose down
```

### Rebuild Application Only
```bash
docker-compose build app
docker-compose up -d app
```

## Application Access

- **API**: http://localhost:8080
- **H2 Console**: http://localhost:8080/h2-console
  - JDBC URL: `jdbc:h2:mem:testdb`
  - Username: `sa`
  - Password: (empty)
- **Swagger UI**: http://localhost:8080/swagger-ui
- **Health Check**: http://localhost:8080/actuator/health

## Environment Variables

The application is configured with the following environment variables in Docker Compose:

- `SPRING_DATA_REDIS_HOST=redis` - Redis connection
- `APP_REDIS_ENABLED=true` - Enable Redis features
- `SPRING_CACHE_TYPE=redis` - Use Redis for caching
- Rate limiting and logging configuration

## Volumes

- `redis_data` - Persistent storage for Redis data

## Network

- `digitalwallet-network` - Bridge network for service communication

## Troubleshooting

### Check Service Health
```bash
docker-compose ps
```

### Access Container Shell
```bash
# Application container
docker-compose exec app sh

# Redis container
docker-compose exec redis sh
```

### Check Redis Connection
```bash
docker-compose exec redis redis-cli ping
```

### View Application Logs for Errors
```bash
docker-compose logs app | grep ERROR
```