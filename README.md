# Tenant-Aware Multi-Version Microservice Router

A dynamic routing system that directs client requests to specific microservice versions based on tenant-specific policies without replicating service infrastructure. This invention enables version-aware, tenant-scoped routing for cloud-native SaaS platforms.

## 🎯 Purpose

This system dynamically routes client requests to specific microservice versions (like v1, v2, v2-beta, etc.) based on the tenant identity. Each request includes a tenant ID, and the service determines the correct version using a Redis-backed policy store. It returns the target service endpoint (e.g., `orderservice-v1.svc.cluster.local`). The goal is to enable version-aware, tenant-scoped routing without duplicating microservice infrastructure.

## ✨ Key Features

- **Dynamic Tenant-to-Version Mapping**: Routes requests based on tenant identity stored in Redis
- **Multiple Context Extraction Methods**: Supports tenant ID from HTTP headers, query parameters, or request body
- **Real-time Policy Updates**: Update tenant-version mappings without service restarts
- **Policy Aliases**: Support for `latest` alias that resolves to configured default version
- **Fallback Handling**: Returns `default` version when tenant mapping is missing
- **Reverse Proxy Support**: Optional proxy endpoint to forward requests to versioned services
- **Kubernetes Ready**: Complete manifests for deployment in K8s clusters
- **Service Mesh Integration**: Example Istio VirtualService and DestinationRule configurations
- **Comprehensive Logging**: All routing decisions logged for audit and analytics

## 🏗️ Architecture

```
┌─────────────┐
│   Client    │
│ Application │
└──────┬──────┘
       │ HTTP Request + Tenant Context
       ▼
┌─────────────────────────────────────┐
│   Tenant-Aware MVR Service         │
│  ┌──────────────────────────────┐  │
│  │ Request Context Extractor     │  │
│  │ (Header/Query/Body)           │  │
│  └───────────┬──────────────────┘  │
│              ▼                        │
│  ┌──────────────────────────────┐  │
│  │ RouterController              │  │
│  │ (REST + Proxy Endpoints)      │  │
│  └───────────┬──────────────────┘  │
│              ▼                        │
│  ┌──────────────────────────────┐  │
│  │ PolicyService                 │  │
│  │ (Routing Policy Engine)       │  │
│  └───────────┬──────────────────┘  │
└──────────────┼──────────────────────┘
               │
               ▼
        ┌──────────────┐
        │     Redis    │
        │ Policy Store │
        └──────────────┘
               │
               ▼
        ┌─────────────────────┐
        │  Service Mesh / K8s │
        │  ┌───────────────┐  │
        │  │ Service v1    │  │
        │  │ Service v2    │  │
        │  │ Service v2-beta│ │
        │  └───────────────┘  │
        └─────────────────────┘
```

See [docs/architecture-diagram.mmd](docs/architecture-diagram.mmd) for the detailed Mermaid diagram.

## 🚀 Quick Start

### Prerequisites

- Java 17 or higher
- Maven 3.6+
- Docker and Docker Compose
- (Optional) Kubernetes cluster for K8s deployment

### Local Development

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd tenant-mvr
   ```

2. **Build the application**
   ```bash
   mvn clean package -DskipTests
   ```

3. **Start with Docker Compose**
   ```bash
   docker-compose up --build -d
   ```

4. **Verify containers are running**
   ```bash
   docker ps
   ```

5. **Test the routing endpoint**
   ```bash
   curl -X POST http://localhost:8080/api/route \
     -H "Content-Type: application/json" \
     -d '{"tenant_id":"tenantA","service_url":"orderservice"}'
   ```

   Expected response:
   ```json
   {
     "tenantId": "tenantA",
     "version": "v1",
     "targetService": "orderservice-v1.svc.cluster.local"
   }
   ```

## 📡 API Endpoints

### POST /api/route

Resolves the target service version for a tenant and service combination.

**Request Body:**
```json
{
  "tenant_id": "tenantA",
  "service_url": "orderservice"
}
```

**Response:**
```json
{
  "tenantId": "tenantA",
  "version": "v1",
  "targetService": "orderservice-v1.svc.cluster.local"
}
```

### GET /api/route

Alternative endpoint that accepts tenant ID via header or query parameter.

**Example with Header:**
```bash
curl -H "X-Tenant-Id: tenantA" \
  "http://localhost:8080/api/route?service_url=orderservice"
```

**Example with Query Parameter:**
```bash
curl "http://localhost:8080/api/route?tenant_id=tenantA&service_url=orderservice"
```

### POST /api/policy/update

Updates the tenant-version mapping dynamically.

**Request Body:**
```json
{
  "tenant": "tenantA",
  "version": "v3"
}
```

**Response:** `204 No Content`

### GET /api/proxy/**

Proxies requests to the target versioned service.

**Example:**
```bash
curl "http://localhost:8080/api/proxy/orders?tenant_id=tenantA&service_url=orderservice"
```

## 🔧 Configuration

### Application Properties

Edit `src/main/resources/application.properties`:

```properties
server.port=8080

# Redis connection (overridable via env)
spring.data.redis.host=${REDIS_HOST:redis}
spring.data.redis.port=${REDIS_PORT:6379}

# Routing defaults
app.version.latest=v1
app.clusterDomain=svc.cluster.local
app.namespace=
```

### Tenant Policies

Initial policies are loaded from `src/main/resources/tenant-policies.json`:

```json
{
  "tenantA": "v1",
  "tenantB": "v2",
  "tenantC": "v2-beta",
  "tenantDefault": "v1"
}
```

- Use `"latest"` as a version value to resolve to `app.version.latest`
- Missing tenant mappings default to `"default"` version

## 🐳 Docker Deployment

### Build and Run

```bash
# Build the JAR
mvn clean package -DskipTests

# Start services
docker-compose up --build -d

# View logs
docker logs tenant-mvr-tenant-router-1
docker logs tenant-mvr-redis-1

# Stop services
docker-compose down
```

### Docker Compose Services

- **redis**: Redis 7.2 on port 6379
- **tenant-router**: Spring Boot application on port 8080

## ☸️ Kubernetes Deployment

### Prerequisites

- Kubernetes cluster
- kubectl configured
- (Optional) Istio service mesh installed

### Deploy

1. **Build and push Docker image** (update `k8s/deployment.yaml` with your image registry)

2. **Apply Kubernetes manifests**
   ```bash
   kubectl apply -f k8s/
   ```

3. **Verify deployment**
   ```bash
   kubectl get pods
   kubectl get services
   ```

4. **Port forward for testing**
   ```bash
   kubectl port-forward svc/tenant-router-service 8080:8080
   ```

### Kubernetes Manifests

- `k8s/deployment.yaml` - Tenant router deployment
- `k8s/service.yaml` - Tenant router service (ClusterIP)
- `k8s/redis-deployment.yaml` - Redis deployment
- `k8s/redis-service.yaml` - Redis service (ClusterIP)

### Istio Integration

Example Istio configurations are provided in `k8s/istio/`:

- `k8s/istio/virtualservice.yaml` - Routes based on `x-tenant-version` header
- `k8s/istio/destinationrule.yaml` - Defines version subsets

## 🧪 Testing

### Manual Testing

1. **Check Redis policies**
   ```bash
   docker exec tenant-mvr-redis-1 redis-cli HGETALL tenant_versions
   ```

2. **Test route resolution**
   ```bash
   curl -X POST http://localhost:8080/api/route \
     -H "Content-Type: application/json" \
     -d '{"tenant_id":"tenantA","service_url":"orderservice"}'
   ```

3. **Update policy**
   ```bash
   curl -X POST http://localhost:8080/api/policy/update \
     -H "Content-Type: application/json" \
     -d '{"tenant":"tenantA","version":"v3"}'
   ```

4. **Verify updated routing**
   ```bash
   curl -X POST http://localhost:8080/api/route \
     -H "Content-Type: application/json" \
     -d '{"tenant_id":"tenantA","service_url":"orderservice"}'
   ```

5. **View application logs**
   ```bash
   docker logs tenant-mvr-tenant-router-1 --since 10s
   ```

## 📁 Project Structure

```
tenant-mvr/
├── src/
│   └── main/
│       ├── java/com/example/mvr/
│       │   ├── TenantMvrApplication.java       # Main application class
│       │   ├── controller/
│       │   │   └── RouterController.java       # REST endpoints
│       │   ├── service/
│       │   │   └── PolicyService.java          # Policy engine
│       │   ├── context/
│       │   │   └── RequestContextExtractor.java # Tenant ID extraction
│       │   ├── config/
│       │   │   └── PolicyLoader.java           # Startup policy loader
│       │   └── model/
│       │       ├── RouteRequest.java
│       │       ├── RouteResponse.java
│       │       └── PolicyUpdateRequest.java
│       └── resources/
│           ├── application.properties          # Configuration
│           └── tenant-policies.json           # Initial policies
├── k8s/
│   ├── deployment.yaml                         # K8s deployment
│   ├── service.yaml                            # K8s service
│   ├── redis-deployment.yaml                    # Redis deployment
│   ├── redis-service.yaml                      # Redis service
│   └── istio/
│       ├── virtualservice.yaml                  # Istio routing
│       └── destinationrule.yaml                 # Istio subsets
├── docs/
│   └── architecture-diagram.mmd                # Architecture diagram
├── Dockerfile                                   # Container image
├── docker-compose.yml                           # Local deployment
└── pom.xml                                      # Maven configuration
```

## 🔬 Technology Stack

- **Framework**: Spring Boot 3.3.4
- **Language**: Java 17
- **Build Tool**: Maven
- **Data Store**: Redis 7.2
- **Container Runtime**: Docker
- **Orchestration**: Kubernetes
- **Service Mesh**: Istio (optional)

## 📊 Key Components

### RequestContextExtractor

Extracts tenant ID from multiple sources in priority order:
1. HTTP Header: `X-Tenant-Id`
2. Query Parameter: `tenant_id`
3. Request Body: `tenant_id` field

**File**: `src/main/java/com/example/mvr/context/RequestContextExtractor.java`

### PolicyService

Manages tenant-version mappings:
- Loads initial policies from JSON
- Resolves version aliases (e.g., `latest`)
- Builds target service FQDNs
- Updates policies dynamically

**File**: `src/main/java/com/example/mvr/service/PolicyService.java`

### RouterController

REST API endpoints:
- `/api/route` - Route resolution (POST/GET)
- `/api/policy/update` - Policy updates
- `/api/proxy/**` - Request proxying

**File**: `src/main/java/com/example/mvr/controller/RouterController.java`

## 🎓 Use Cases

1. **Legacy Client Support**: Route legacy tenants to older service versions
2. **Beta Testing**: Direct beta tenants to experimental versions
3. **Gradual Rollouts**: Gradually migrate tenants to new versions
4. **Compliance Isolation**: Route compliant tenants to specific versions
5. **A/B Testing**: Split traffic between versions for experimentation

## 🔒 Security Considerations

- Tenant ID extraction should be validated and sanitized
- Policy updates should be secured with authentication/authorization
- Redis should be secured with authentication in production
- Consider rate limiting for API endpoints
- Log sensitive tenant information carefully

## 🚧 Future Enhancements

- [ ] Weighted routing (percentage-based version distribution)
- [ ] Sticky session support
- [ ] Health check integration for version availability
- [ ] Metrics and observability (Prometheus, Grafana)
- [ ] Web UI for policy management
- [ ] Multi-region support
- [ ] Policy versioning and rollback

## 📝 License

This project is part of an invention disclosure. All rights reserved.

## 👥 Authors

- Developed as part of the Tenant-Aware Multi-Version Microservice Router invention

## 📚 References

- Spring Boot Documentation: https://spring.io/projects/spring-boot
- Redis Documentation: https://redis.io/documentation
- Kubernetes Documentation: https://kubernetes.io/docs
- Istio Documentation: https://istio.io/latest/docs

## 🤝 Contributing

This is a research/invention project. For questions or contributions, please contact the project maintainers.

---

**Technology Readiness Level (TRL)**: TRL 6 - Technology demonstrated in a relevant environment

**Status**: ✅ Production-ready for containerized deployments

