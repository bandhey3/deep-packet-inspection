# Deep Packet Inspection (DPI) System

## 🛡️ Overview

The **Deep Packet Inspection System** is a production-grade, cloud-native microservices platform that monitors, analyzes, and protects network traffic in real time. It inspects packet payloads for threats such as SQL injection, XSS, DDoS, malware, and more — blocking malicious traffic automatically and notifying security teams instantly.

---

## 🏗️ Architecture

![DPI](images/dpi_architecture_diagram.svg)     

---

## 🧩 Services

| Service | Port | Technology | Responsibility |
|---|---|---|---|
| **api-gateway** | 8080 | Spring Cloud Gateway | Routing, CORS, retry, Swagger aggregation |
| **discovery-service** | 8761 | Netflix Eureka | Service registry and discovery |
| **dpi-engine** | 4001 | Spring Boot + Kafka | Core packet inspection pipeline |
| **signature-service** | 4002 | Spring Boot + PostgreSQL | Threat signature rules management |
| **firewall-service** | 4003 | Spring Boot + PostgreSQL | IP blocking and unblocking |
| **rate-limiter-service** | 4004 | Spring Boot + Redis | Sliding window rate limiting |
| **alert-service** | 4005 | Spring Boot + Kafka + PostgreSQL | Alert persistence and email |
| **notification-service** | 4006 | Spring Boot + Kafka + Fast2SMS | Email + SMS notifications |
| **audit-service** | 4007 | Spring Boot + Kafka + PostgreSQL | Immutable audit trail |

---

## ⚠️ Problems Solved

### 1. SQL Injection
- **Problem:** Attackers inject malicious SQL into HTTP payloads to dump or destroy databases.
- **Solution:** `InjectionDetector` scans payloads with compiled regex patterns for `UNION SELECT`, `DROP TABLE`, `OR 1=1` and similar constructs. Detected packets are blocked immediately and the source IP is auto-added to the firewall blocklist.

### 2. XSS (Cross-Site Scripting)
- **Problem:** Malicious scripts injected into web requests steal cookies or hijack sessions.
- **Solution:** `InjectionDetector` matches `<script>`, `javascript:`, `onerror=` and other XSS patterns. Blocked at the inspection layer before reaching any backend service.

### 3. DDoS / HTTP Flood
- **Problem:** A single IP sends thousands of requests per second to overwhelm services.
- **Solution:** `SlidingWindowRateLimiter` uses Redis sorted sets to count requests per IP per window. Once the limit is exceeded, all further requests from that IP are blocked and a `DDOS` threat event is published to Kafka.

### 4. Brute Force
- **Problem:** Attackers try thousands of password combinations to gain unauthorized access.
- **Solution:** `BehavioralDetector` recognises repeated authentication failure patterns in payloads and blocks the source IP.

### 5. Port Scanning
- **Problem:** Attackers probe services by connecting to sensitive ports (22, 3306, 5432 etc.) to map the network.
- **Solution:** `BehavioralDetector` detects external IPs connecting to known sensitive ports and raises a `PORT_SCAN` alert.

### 6. Malware / Ransomware / Trojan
- **Problem:** Malicious payloads carry executable signatures, ransomware messages, or Windows API abuse patterns.
- **Solution:** `MalwareDetector` scans for PE headers, base64-encoded executables, ransomware keywords, and Windows process injection APIs.

### 7. DNS Tunneling
- **Problem:** Attackers exfiltrate data or establish C2 channels by encoding data in unusually long DNS subdomains.
- **Solution:** `NetworkDetector` detects abnormally long DNS subdomains using regex and raises a `DNS_TUNNELING` alert.

### 8. Command Injection
- **Problem:** Shell commands embedded in HTTP payloads execute on the server.
- **Solution:** `InjectionDetector` matches shell metacharacters (`|`, `&&`, `` ` ``) followed by system commands (`wget`, `curl`, `bash`, `cat`).

### 9. Protocol Anomaly
- **Problem:** Non-HTTP traffic appears on HTTP ports, or oversized payloads indicate data exfiltration.
- **Solution:** `AnomalyDetectionService` checks protocol vs port consistency and payload size thresholds.

### 10. Blocklisted IPs
- **Problem:** Known malicious IPs continue attempting connections even after being identified.
- **Solution:** `FirewallClient` checks every packet's source IP against the blocklist *before* any detection runs — blocklisted packets are rejected instantly without consuming detector resources.

---

## 🔁 How It Works

```
1. Client sends HTTP request → api-gateway (port 8080)
2. Gateway routes to dpi-engine (POST /api/inspect)
3. dpi-engine runs 8-step inspection pipeline:
   ├── Step 1: Firewall check     (is IP blocklisted?)
   ├── Step 2: Rate limit check   (is IP flooding?)
   ├── Step 3: InjectionDetector  (SQL/XSS/CMDi/Path traversal)
   ├── Step 4: NetworkDetector    (scanner UA, DNS tunnel, HTTP flood)
   ├── Step 5: BehavioralDetector (brute force, port scan, botnet)
   ├── Step 6: MalwareDetector    (malware, ransomware, trojan)
   ├── Step 7: SignatureScanService → signature-service (custom rules)
   └── Step 8: AnomalyDetection   (protocol mismatch, oversized payload)
4. If threat detected:
   ├── Publish AlertEvent → dpi-threat-events (Kafka)
   ├── Publish AuditEvent → audit-events (Kafka)
   └── Auto-block IP via firewall-service (CRITICAL/HIGH only)
5. alert-service consumes AlertEvent:
   ├── Persists alert to PostgreSQL
   └── Sends email for HIGH/CRITICAL
6. notification-service consumes AlertEvent:
   ├── Sends email (JavaMail/Gmail)
   └── Sends SMS via Fast2SMS (CRITICAL only)
7. audit-service consumes AuditEvent:
   └── Persists immutable audit log to PostgreSQL
8. InspectionResponse returned to client
```

---

## 🚀 Quick Start

### Prerequisites

- Java 21
- Maven 3.9+
- Docker Desktop
- Git

### Step 1 — Clone and Build

```bash
git clone https://github.com/your-org/deep-packet-inspection-system.git
cd deep-packet-inspection-system
mvn clean package -DskipTests
```

### Step 2 — Configure Environment

Edit `infrastructure/.env`:

```properties
# ── PostgreSQL ────────────────────────────────────────────────────────────────
POSTGRES_USER=dpi_user
POSTGRES_PASSWORD=dpi_secret
POSTGRES_PORT=5432

# one database per service
ENGINE_DB=enginedb
SIGNATURE_DB=signaturedb
FIREWALL_DB=firewalldb
ALERT_DB=alertdb
NOTIFICATION_DB=notificationdb
AUDIT_DB=auditdb

# used by each service's application.yml as ${DB_USER} / ${DB_PASS}
DB_USER=dpi_user
DB_PASS=dpi_secret

# hibernate — use 'validate' in prod, 'update' for local dev only
DDL_AUTO=update
SHOW_SQL=false

# ── Redis ─────────────────────────────────────────────────────────────────────
REDIS_HOST=redis
REDIS_PORT=6379
REDIS_PASS=

# ── Kafka ─────────────────────────────────────────────────────────────────────
KAFKA_BROKERS=kafka:9092

# topic names — must match @KafkaListener in each consumer service
KAFKA_TOPIC_THREAT=dpi-threat-events
KAFKA_TOPIC_FRAUD=fraud-detection-events
KAFKA_TOPIC_AUDIT=audit-events

# ── Eureka ────────────────────────────────────────────────────────────────────
EUREKA_URL=http://discovery:8761/eureka

# ── Mail (notification-service + alert-service) ───────────────────────────────
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USER=dpi
MAIL_PASS=<APP PASSWORD>
MAIL_TO=<RECEIVER-MAIL>
MAIL_FROM=<SENDER-MAIL>


# ── SMS (notification-service) ────────────────────────────────────────────────
SMS_NUMBER=<RECEIVER-NUMBER>
SMS_API_URL=https://www.fast2sms.com/dev/bulkV2
SMS_API_KEY=<ACCESS-KEY>

# ── Rate limiter (rate-limiter-service) ───────────────────────────────────────
WINDOW_SIZE=60
MAX_REQUESTS=100
```

### Step 3 — Start Infrastructure

```bash
cd infrastructure

# Pull images
docker pull postgres:15
docker pull redis:7-alpine
docker pull confluentinc/cp-zookeeper:7.4.0
docker pull confluentinc/cp-kafka:7.4.0

# Start infrastructure
docker-compose up -d postgres redis zookeeper kafka
```

Wait 30 seconds, then create Kafka topics:

```bash
docker-compose up -d kafka-init
docker exec dpi-kafka kafka-topics --create \
--topic audit-events \
--bootstrap-server localhost:9092 \
--partitions 1 --replication-factor 1

docker exec dpi-kafka kafka-topics --create \
--topic dpi-threat-events \
--bootstrap-server localhost:9092 \
--partitions 1 --replication-factor 1

docker exec dpi-kafka kafka-topics --create \
--topic fraud-detection-events \
--bootstrap-server localhost:9092 \
--partitions 1 --replication-factor 1
docker exec dpi-kafka kafka-topics --bootstrap-server localhost:9092 --list
```

### Step 4 — Start All Services

```bash
# Start in order
docker-compose up -d --build discovery
docker-compose up -d --build signature-service firewall-service rate-limiter-service
docker-compose up -d --build dpi-engine
docker-compose up -d --build alert-service notification-service audit-service
docker-compose up -d --build api-gateway
```

Or start everything at once:

```bash
docker-compose up -d --build
```

### Step 5 — Verify

| URL | Purpose |
|---|---|
| http://localhost:8761 | Eureka dashboard — all 8 services |
| http://localhost:8080/swagger-ui.html | Swagger UI — all APIs |
| http://localhost:9090 | Prometheus metrics |

---

## 🧪 Testing

### Test SQL Injection (should BLOCK):

```bash
curl -X POST http://localhost:8080/api/inspect \
  -H "Content-Type: application/json" \
  -d '{
    "sourceIp": "1.2.3.4",
    "destinationIp": "10.0.0.1",
    "sourcePort": 12345,
    "destinationPort": 80,
    "protocol": "HTTP",
    "payload": "SELECT * FROM users UNION SELECT password FROM admin--"
  }'
```

Expected:
```json
{
  "threatDetected": true,
  "threatType": "SQL_INJECTION",
  "severity": "HIGH",
  "actionTaken": "BLOCK"
}
```

### Test Clean Packet (should ALLOW):

```bash
curl -X POST http://localhost:8080/api/inspect \
  -H "Content-Type: application/json" \
  -d '{
    "sourceIp": "192.168.1.1",
    "destinationIp": "10.0.0.1",
    "sourcePort": 54321,
    "destinationPort": 80,
    "protocol": "HTTP",
    "payload": "GET /index.html HTTP/1.1"
  }'
```

### Verify Pipeline:

```bash
# Check alerts saved
curl http://localhost:8080/api/alerts

# Check audit trail
curl http://localhost:8080/api/audit

# Check blocked IPs
curl http://localhost:8080/api/firewall/blocked

# Check notifications sent
curl http://localhost:8080/api/notifications
```

### Run Integration Tests:

```bash
cd deep-packet-inspection-system
mvn verify -pl integration-tests
```

---

## 📊 Threat Types Detected

| Threat | Detector | Severity | Action |
|---|---|---|---|
| SQL_INJECTION | InjectionDetector | HIGH | BLOCK + auto-block IP |
| XSS | InjectionDetector | HIGH | BLOCK |
| COMMAND_INJECTION | InjectionDetector | HIGH | BLOCK |
| PATH_TRAVERSAL | InjectionDetector | HIGH | BLOCK |
| HTTP_FLOOD | NetworkDetector | HIGH | BLOCK |
| DNS_TUNNELING | NetworkDetector | HIGH | BLOCK |
| SUSPICIOUS_USER_AGENT | NetworkDetector | MEDIUM | ALERT |
| BRUTE_FORCE | BehavioralDetector | HIGH | BLOCK |
| PORT_SCAN | BehavioralDetector | MEDIUM | ALERT |
| BOTNET_TRAFFIC | BehavioralDetector | CRITICAL | BLOCK |
| RANSOMWARE | MalwareDetector | CRITICAL | BLOCK |
| TROJAN | MalwareDetector | CRITICAL | BLOCK |
| MALWARE | MalwareDetector | CRITICAL | BLOCK |
| PROTOCOL_ANOMALY | AnomalyDetectionService | MEDIUM | ALERT |
| DDOS | Rate Limiter | HIGH | BLOCK |

---

## 📁 Project Structure

```
deep-packet-inspection-system/
├── common/                  # Shared DTOs, enums, exceptions
├── discovery-service/       # Eureka server :8761
├── api-gateway/             # Spring Cloud Gateway :8080
├── dpi-engine/              # Core inspection engine :4001
├── signature-service/       # Custom signature rules :4002
├── firewall-service/        # IP blocklist management :4003
├── rate-limiter-service/    # Redis sliding window :4004
├── alert-service/           # Alert persistence + email :4005
├── notification-service/    # Email + Fast2SMS :4006
├── audit-service/           # Immutable audit trail :4007
├── integration-tests/       # Cross-service Testcontainers ITs
└── infrastructure/          # Docker Compose + configs
```

---

## 🔧 Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.3.5 |
| Service Discovery | Spring Cloud Netflix Eureka |
| API Gateway | Spring Cloud Gateway |
| Messaging | Apache Kafka 3.7 |
| Databases | PostgreSQL 15, Redis 7 |
| Service Communication | OpenFeign |
| Containerization | Docker + Docker Compose |
| Monitoring | Prometheus |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Testing | JUnit 5, Mockito, Testcontainers |
| SMS | Fast2SMS API |
| Build | Maven 3.9 |

---

## 📧 Notification Channels

| Severity | Email | SMS (Fast2SMS) |
|---|---|---|
| CRITICAL | ✅ | ✅ |
| HIGH | ✅ | ❌ |
| MEDIUM | ✅ | ❌ |
| LOW | ❌ | ❌ |

---

## 🔒 Security Design

- All IPs checked against blocklist **before** any detection runs
- CRITICAL/HIGH threats **auto-block** the source IP via firewall-service
- Rate limiting prevents DDoS using Redis sliding window algorithm
- Audit logs are **immutable** — no updates, no deletes, append-only
- All inter-service calls have **fallbacks** — system degrades gracefully
- CORS handled centrally at the gateway — no per-service config needed

---

## 📄 Documented By

### Software Development Engineer — [Lucky Kumar Bandhey](https://www.linkedin.com/in/luckybandhey01)

---

## 🗺️ System Design

### Request Flow

```
Client
  │ HTTP POST /api/inspect
  ▼
API Gateway :8080
  │ routes via Eureka lb://
  ▼
DPI Engine :4001
  ├── Step 1 ── Firewall check     ──► firewall-service :4003 (Feign)
  ├── Step 2 ── Rate limit check   ──► rate-limiter-service :4004 (Feign / Redis)
  ├── Step 3 ── InjectionDetector  (local — SQL, XSS, CMDi, Path traversal)
  ├── Step 4 ── NetworkDetector    (local — scanner UA, DNS tunnel, HTTP flood)
  ├── Step 5 ── BehavioralDetector (local — brute force, port scan, botnet)
  ├── Step 6 ── MalwareDetector    (local — ransomware, trojan, malware)
  ├── Step 7 ── SignatureScanService ──► signature-service :4002 (Feign / PostgreSQL)
  └── Step 8 ── AnomalyDetectionService (local — protocol anomaly)
        │
        │ if threat detected
        ├──► Publish AlertEvent ──► dpi-threat-events (Kafka)
        ├──► Publish AuditEvent ──► audit-events (Kafka)
        └──► Auto-block IP ──► firewall-service (Feign) [CRITICAL/HIGH only]
        │
        │ Kafka consumers (async)
        ├──► alert-service :4005 ──► saves to PostgreSQL + sends email
        ├──► notification-service :4006 ──► email (JavaMail) + SMS (Fast2SMS)
        └──► audit-service :4007 ──► immutable audit log in PostgreSQL
        │
        ▼
  InspectionResponse { threatDetected, threatType, severity, actionTaken }
```

### Sequence Diagram
![DPI](images/dpi_sequence_diagram.svg)



### Service Communication

| Type | Used for | Technology |
|---|---|---|
| Sync (Feign) | engine → firewall, rate-limiter, signature | OpenFeign + Eureka LB |
| Async (Kafka) | engine → alert, notification, audit | Apache Kafka |
| Discovery | all services register and resolve | Netflix Eureka |

### Data Stores

| Store | Used by | Purpose |
|---|---|---|
| PostgreSQL | signature, firewall, alert, notification, audit | Persistent storage |
| Redis | rate-limiter | Sliding window counters |
| Kafka | dpi-engine (producer), alert/notification/audit (consumer) | Event streaming |

### Detector Priority Order

Detectors run in ascending priority — **first match wins**, no further detection:

```
Priority 1 — InjectionDetector    (SQL, XSS, command injection, path traversal)
Priority 2 — NetworkDetector      (scanner UA, DNS tunneling, HTTP flood)
Priority 3 — BehavioralDetector   (brute force, port scan, botnet C2)
Priority 4 — MalwareDetector      (ransomware, trojan, PE headers)
         ↓   (if no local detector fires)
             SignatureScanService  → signature-service (custom DB rules)
             AnomalyDetectionService → protocol mismatch, oversized payload
```

### Fault Tolerance

Every Feign client has a fallback:

| Client | Fallback behaviour |
|---|---|
| `FirewallClientFallback` | Assumes IP is NOT blocked (fail-open) |
| `RateLimiterClientFallback` | Allows request (fail-open) |
| `SignatureClientFallback` | Returns CLEAN — no match (fail-open) |

Kafka consumers are idempotent — duplicate events are detected via `eventId` / `alertId` UUID check before persisting.#   d e e p - p a c k e t - i n s p e c t i o n - s y s t e m 
 
 