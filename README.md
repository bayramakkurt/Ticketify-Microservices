# Ticketify Microservices

Enterprise-grade event-driven biletleme sistemi. Bu proje modern **mikroservis mimarisi**, **Kafka event streaming**, **OAuth2/JWT güvenlik** ve **Circuit Breaker resilience pattern**'leri kullanılarak geliştirilmiştir.

---

## 📋 İçindekiler

- [Genel Bakış](#genel-bakış)
- [Mimari Yapı](#mimari-yapı)
- [Teknoloji Stack](#teknoloji-stack)
- [Temel Özellikler](#temel-özellikler)
- [Kurulum](#kurulum)
- [Yapılandırma](#yapılandırma)
- [Geliştirme Notları](#geliştirme-notları)
- [Event Akışı](#event-akışı)
- [Güvenlik](#güvenlik)
- [Deployment](#deployment)

---

## 🎯 Genel Bakış

**Ticketify Microservices**, production-ready bir biletleme platformudur. Sistem, yüksek trafikli ortamlarda çalışmak üzere tasarlanmış 4 bağımsız mikroservisten oluşmaktadır.

### Mikroservisler

| Servis                | Sorumluluk                                | Port | Database | Message Queue  |
| --------------------- | ----------------------------------------- | ---- | -------- | -------------- |
| **API Gateway**       | Routing, Authentication, Circuit Breaking | 8090 | -        | -              |
| **Inventory Service** | Stok yönetimi, seat availability kontrolü | 8080 | MySQL    | -              |
| **Booking Service**   | Rezervasyon oluşturma, event publishing   | 8081 | MySQL    | Kafka Producer |
| **Order Service**     | Sipariş işleme, booking event consuming   | 8082 | MySQL    | Kafka Consumer |

### İş Akışı

```
1. Client → API Gateway → Inventory Service (Check availability)
2. Client → API Gateway → Booking Service (Create booking + Publish event)
3. Kafka → Order Service (Consume booking event + Process order)
```

---

## 🏗️ Mimari Yapı

### System Architecture

```
                                    ┌─────────────────┐
                                    │   Keycloak IAM  │
                                    │  (OAuth2/OIDC)  │
                                    └────────┬────────┘
                                             │ JWT Validation
                    ┌────────────────────────▼───────────────────────┐
                    │            API Gateway                         │
                    │  • Request Routing                             │
         Client ────►  • JWT Authentication                          │
   (Web/Mobile/API) │  • Circuit Breaker (Resilience4j)             │
                    │  • Rate Limiting                               │
                    │  • Centralized Swagger Documentation           │
                    └─────┬────────────┬──────────────┬──────────────┘
                          │            │              │
              ┌───────────▼──┐   ┌────▼─────────┐  ┌─▼─────────────┐
              │  Inventory   │   │   Booking    │  │    Order      │
              │   Service    │   │   Service    │  │   Service     │
              │              │   │              │  │               │
              │ • Seat Mgmt  │   │ • Reserve    │  │ • Process     │
              │ • Availability│  │ • Validate   │  │ • Finalize    │
              └──────┬───────┘   └──────┬───────┘  └───────▲───────┘
                     │                  │                  │
                     │    ┌─────────────▼──────────────────┘
                     │    │
                     │    │    ┌──────────────────────┐
                     │    └───►│   Kafka Cluster      │
                     │         │  Topic: booking      │
                     │         │  • Event Streaming   │
                     │         │  • Async Processing  │
                     │         │  • Decoupling        │
                     │         └──────────────────────┘
                     │
                     │         ┌──────────────────────┐
                     └────────►│   MySQL Database     │◄───┘
                               │  Schema: ticketing   │
                               │  • Inventory         │
                               │  • Bookings          │
                               │  • Orders            │
                               └──────────────────────┘
```

### Event-Driven Architecture

#### Synchronous Communication (REST + Circuit Breaker)

- Client → API Gateway → Microservices
- Request-Response pattern
- Resilience4j ile hata toleransı
- Timeout: 3s, Retry: 3 attempts

#### Asynchronous Communication (Kafka)

- Booking Service → Kafka → Order Service
- Event publishing/consuming
- At-least-once delivery guarantee
- Consumer group: `order-service`

### Servis İletişim Matrisi

| From Service    | To Service        | Type  | Protocol             | Purpose            |
| --------------- | ----------------- | ----- | -------------------- | ------------------ |
| API Gateway     | All Services      | Sync  | HTTP/REST            | Request routing    |
| Booking Service | Inventory Service | Sync  | HTTP/REST            | Availability check |
| Booking Service | Kafka             | Async | TCP (Kafka Protocol) | Event publishing   |
| Order Service   | Kafka             | Async | TCP (Kafka Protocol) | Event consuming    |
| Order Service   | Inventory Service | Sync  | HTTP/REST            | Stock update       |

---

## 🚀 Teknoloji Stack

### Backend & Framework

| Teknoloji            | Versiyon | Kullanım Amacı                 |
| -------------------- | -------- | ------------------------------ |
| Java                 | 17 LTS   | Core language                  |
| Spring Boot          | 3.5.11   | Application framework          |
| Spring Cloud Gateway | 2025.0.1 | API Gateway implementation     |
| Spring Data JPA      | 3.5.11   | ORM ve database operations     |
| Spring Security      | 3.5.11   | Authentication & Authorization |
| Spring Kafka         | 3.5.11   | Event streaming integration    |

### Database & Persistence

- **MySQL 8.3.0** - ACID compliant relational database
- **Hibernate** - JPA implementation
- **Connection Pooling** - HikariCP (default in Spring Boot)

### Message Broker & Event Streaming

- **Apache Kafka 7.5.0** (Confluent Platform)
  - Topic: `booking` (1 partition, replication factor: 1)
  - Consumer Group: `order-service`
- **Zookeeper 7.5.0** - Kafka cluster coordination
- **Schema Registry 7.5.0** - Schema versioning (optional)
- **Kafka UI** - Web-based monitoring tool

### Security & Identity Management

- **Keycloak 24.0.1**
  - OpenID Connect (OIDC) provider
  - OAuth2 Authorization Server
  - JWT token generation/validation
  - User & role management
- **Spring Security OAuth2 Resource Server**
  - JWT-based authentication
  - Stateless security
  - Role-based access control (RBAC)

### Resilience & Fault Tolerance

- **Resilience4j**
  - **Circuit Breaker**: Cascade failure prevention
  - **Retry**: Automatic retry mechanism (max: 3)
  - **Time Limiter**: Timeout management (3s)
  - **Rate Limiter**: Request throttling (optional)

### API Documentation

- **SpringDoc OpenAPI 2.8.0**
  - OpenAPI 3.0 specification
  - Automatic API documentation generation
- **Swagger UI**
  - Interactive API testing
  - Centralized documentation via API Gateway

### Container & Orchestration

- **Docker** - Container runtime
- **Docker Compose** - Multi-container orchestration
- **Volumes** - Data persistence

### Build & Dependency Management

- **Maven 3.6+** - Build automation
- **Maven Wrapper** - Embedded Maven version

---

## ⭐ Temel Özellikler

### 1. API Gateway Pattern

**Single Entry Point** ile tüm mikroservislere merkezi erişim:

- ✅ Request routing ve load balancing
- ✅ Centralized authentication/authorization
- ✅ Circuit breaker ile fault tolerance
- ✅ Unified Swagger documentation
- ✅ CORS handling
- ✅ Request/Response logging

**Circuit Breaker Yapılandırması:**

```properties
Sliding Window: COUNT_BASED (8 requests)
Failure Threshold: 50%
Open State Duration: 5 seconds
Timeout: 3 seconds
Max Retry: 3 attempts
Wait Duration: 2 seconds between retries
```

### 2. Event-Driven Architecture (EDA)

**Apache Kafka** ile asenkron event streaming:

- ✅ Loose coupling - servisler birbirinden bağımsız
- ✅ High throughput - saniyede binlerce event
- ✅ Scalability - horizontal scaling desteği
- ✅ Fault tolerance - event replay imkanı
- ✅ At-least-once delivery guarantee

**Event Flow:**

```
BookingService (Producer) → Kafka Topic: "booking" → OrderService (Consumer)
```

### 3. Security First Approach

**Keycloak** IAM entegrasyonu:

- ✅ OAuth2 / OpenID Connect protokolleri
- ✅ JWT-based stateless authentication
- ✅ Role-Based Access Control (RBAC)
- ✅ Multi-realm support
- ✅ Social login ready (Google, Facebook, vb.)
- ✅ Token refresh mechanism

### 4. Resilience & Fault Tolerance

**Resilience4j** ile production-ready dayanıklılık:

- ✅ **Circuit Breaker**: Hızlı fail, cascade failure önleme
- ✅ **Retry**: Transient error handling
- ✅ **Timeout**: Hung request önleme
- ✅ **Bulkhead**: Resource isolation
- ✅ **Rate Limiter**: DDoS protection (opsiyonel)

### 5. Database Per Service Pattern

Her mikroservisin kendi veritabanı:

- ✅ Data ownership - her servis kendi datasına sahip
- ✅ Technology diversity - farklı DB türleri kullanılabilir
- ✅ Independent scaling
- ✅ Fault isolation
- ⚠️ Eventual consistency - Event-driven synchronization

### 6. Observability

**Production-ready monitoring:**

- ✅ Spring Boot Actuator endpoints
- ✅ Health checks (liveness/readiness)
- ✅ Metrics (JVM, HTTP, custom)
- ✅ Circuit breaker dashboard
- ✅ Kafka UI ile event monitoring

### 7. Containerization

**Docker-based deployment:**

- ✅ Infrastructure as Code (docker-compose.yml)
- ✅ One-command startup
- ✅ Volume-based data persistence
- ✅ Network isolation
- ✅ Environment-based configuration

---

## 📦 Kurulum

### Sistem Gereksinimleri

| Gereksinim     | Minimum | Önerilen |
| -------------- | ------- | -------- |
| Java           | 17 LTS  | 17 LTS   |
| Maven          | 3.6+    | 3.8+     |
| Docker         | 20.10+  | 24.0+    |
| Docker Compose | 1.29+   | 2.x      |
| RAM            | 8 GB    | 16 GB    |
| Disk           | 10 GB   | 20 GB    |
| CPU            | 4 core  | 8 core   |

### Hızlı Başlangıç

```bash
# 1. Repository'yi klonlayın
git clone https://github.com/<username>/ticketify-microservices.git
cd ticketify-microservices

# 2. Infrastructure servislerini başlatın (Docker)
docker-compose up -d

# 3. Servislerin ayağa kalkmasını bekleyin (30-60 saniye)
docker-compose ps

# 4. Veritabanı bağlantısını test edin
docker exec -it mysql-ticketing mysql -uroot -ppassword -e "SHOW DATABASES;"

# 5. Kafka'nın hazır olduğunu kontrol edin
docker logs kafka-broker | grep "started (kafka.server.KafkaServer)"
```

---

## ⚙️ Yapılandırma

### 1. Application Properties Ayarları

Her servisteki `application.properties` dosyasını oluşturmak için `.example` dosyalarını kopyalayın:

```bash
# Her servis için
cp api-gateway/src/main/resources/application.properties.example \
   api-gateway/src/main/resources/application.properties

cp inventory-service/src/main/resources/application.properties.example \
   inventory-service/src/main/resources/application.properties

cp booking-service/src/main/resources/application.properties.example \
   booking-service/src/main/resources/application.properties

cp order-service/src/main/resources/application.properties.example \
   order-service/src/main/resources/application.properties
```

### 2. MySQL Configuration

**application.properties** içinde güncelleyin:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/ticketing
spring.datasource.username=root
spring.datasource.password=password  # ÜRETİMDE DEĞİŞTİRİN!
spring.jpa.hibernate.ddl-auto=none   # Production için 'none' kullanın
spring.jpa.show-sql=false            # Debug için 'true' yapabilirsiniz
```

**Docker Compose Default Values:**

- Host: `localhost` (veya `mysql-ticketing` container içinden)
- Port: `3306`
- Database: `ticketing`
- Username: `root`
- Password: `password`

### 3. Kafka Configuration

**Producer (Booking Service):**

```properties
spring.kafka.bootstrap-servers=localhost:9092
spring.kafka.template.default-topic=booking
spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer
spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer
```

**Consumer (Order Service):**

```properties
spring.kafka.bootstrap-servers=localhost:9092
spring.kafka.consumer.group-id=order-service
spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.JsonDeserializer
spring.kafka.consumer.properties.spring.json.type.mapping=bookingEvent:com.hba.booking_service.event.BookingEvent
```

### 4. Keycloak Configuration

#### Adım 1: Keycloak Admin Console

```
URL: http://localhost:8091
Username: admin
Password: admin
```

#### Adım 2: Realm Oluşturma

1. Realm ekleyin: `ticketing-security-realm` (veya kendi realm adınız)
2. Client oluşturun:
   ```
   Client ID: ticketing-client
   Client Protocol: openid-connect
   Access Type: public (SPA için) / confidential (Backend için)
   Valid Redirect URIs: http://localhost:8090/*
   ```

#### Adım 3: API Gateway'de Realm Güncellemesi

```properties
keycloak.auth.jwk-set-uri=http://localhost:8091/realms/ticketing-security-realm/protocol/openid-connect/certs
spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8091/realms/ticketing-security-realm
```

#### Adım 4: Test User Oluşturma

```
Username: testuser
Password: test123
Email: test@ticketify.com
Roles: ROLE_USER
```

### 5. Mikroservisleri Başlatma

**Sıralama önemlidir!** Infrastructure → Services → Gateway

```bash
# 1. Infrastructure (zaten çalışıyor olmalı)
docker-compose ps  # Tüm container'lar "Up" durumunda olmalı

# 2. Inventory Service (Port: 8080)
cd inventory-service
mvn clean install -DskipTests
mvn spring-boot:run

# 3. Booking Service (Port: 8081)
cd ../booking-service
mvn clean install -DskipTests
mvn spring-boot:run

# 4. Order Service (Port: 8082)
cd ../order-service
mvn clean install -DskipTests
mvn spring-boot:run

# 5. API Gateway (Port: 8090) - EN SON BAŞLATILMALI
cd ../api-gateway
mvn clean install -DskipTests
mvn spring-boot:run
```

**Alternatif: Parallel Başlatma (ayrı terminal'lerde)**

```bash
# Terminal 1
cd inventory-service && mvn spring-boot:run

# Terminal 2
cd booking-service && mvn spring-boot:run

# Terminal 3
cd order-service && mvn spring-boot:run

# Terminal 4 (diğerleri başladıktan sonra)
cd api-gateway && mvn spring-boot:run
```

### 6. Sistem Health Check

```bash
# API Gateway
curl http://localhost:8090/actuator/health
# Response: {"status":"UP"}

# Inventory Service
curl http://localhost:8080/actuator/health

# Booking Service
curl http://localhost:8081/actuator/health

# Order Service
curl http://localhost:8082/actuator/health
```

### Port Matrisi

| Servis          | Port | Health Check                          | Swagger UI                            |
| --------------- | ---- | ------------------------------------- | ------------------------------------- |
| API Gateway     | 8090 | http://localhost:8090/actuator/health | http://localhost:8090/swagger-ui.html |
| Inventory       | 8080 | http://localhost:8080/actuator/health | http://localhost:8080/swagger-ui.html |
| Booking         | 8081 | http://localhost:8081/actuator/health | http://localhost:8081/swagger-ui.html |
| Order           | 8082 | http://localhost:8082/actuator/health | -                                     |
| Keycloak        | 8091 | -                                     | -                                     |
| MySQL           | 3306 | -                                     | -                                     |
| Kafka           | 9092 | -                                     | -                                     |
| Kafka UI        | 8084 | -                                     | http://localhost:8084                 |
| Zookeeper       | 2181 | -                                     | -                                     |
| Schema Registry | 8083 | -                                     | -                                     |

---

## 🛠️ Geliştirme Notları

### Circuit Breaker Yapılandırması

API Gateway'de Resilience4j Circuit Breaker aktiftir:

- **Sliding Window Size:** 8 istek
- **Failure Rate Threshold:** %50
- **Wait Duration in Open State:** 5 saniye
- **Timeout:** 3 saniye
- **Max Retry Attempts:** 3

### Veritabanı Migration

- `spring.jpa.hibernate.ddl-auto=none` olarak ayarlanmıştır
- Schema değişiklikleri için migration tool (Flyway/Liquibase) kullanımı önerilir
- İlk kurulum için `init.sql` scripti otomatik çalışır

### API Dokümantasyonu

**Swagger UI:** Tüm mikroservislerin API dokümantasyonuna API Gateway üzerinden erişebilirsiniz.

- **Merkezi Dokümantasyon:** http://localhost:8090/swagger-ui.html
- **Inventory Service:** http://localhost:8080/swagger-ui.html
- **Booking Service:** http://localhost:8081/swagger-ui.html

---

## 🔄 Event Akışı

### Kafka Event Architecture

#### Event Schema: BookingEvent

**Topic:** `booking`  
**Partitions:** 1  
**Replication Factor:** 1

**Event Structure:**

```json
{
  "eventId": "EVT-20260305-001",
  "eventType": "BOOKING_CREATED",
  "bookingId": "BK-20260305-001",
  "customerName": "Ahmet Yılmaz",
  "customerEmail": "ahmet@example.com",
  "seatCode": "A1",
  "quantity": 2,
  "totalPrice": 300.0,
  "eventName": "Konser 2026",
  "eventDate": "2026-06-15",
  "timestamp": "2026-03-05T10:30:00.123Z",
  "metadata": {
    "source": "booking-service",
    "version": "1.0",
    "correlationId": "corr-uuid-12345"
  }
}
```

### Event Flow Sequence

```
1. Client → API Gateway → Booking Service
   POST /api/v1/bookings

2. Booking Service → Inventory Service
   GET /api/v1/inventory/check?seatCode=A1&quantity=2

3. Inventory Service → Booking Service
   Response: { "available": true }

4. Booking Service → MySQL
   INSERT INTO bookings ...

5. Booking Service → Kafka Producer
   PUBLISH BookingEvent to "booking" topic

6. Kafka → Order Service (Consumer)
   CONSUME BookingEvent from "booking" topic

7. Order Service → MySQL
   INSERT INTO orders ...

8. Order Service → Inventory Service (Optional)
   PUT /api/v1/inventory/{id}/stock (decrease stock)
```

### Event Types

| Event Type        | Producer          | Consumer                         | Description                  |
| ----------------- | ----------------- | -------------------------------- | ---------------------------- |
| BOOKING_CREATED   | Booking Service   | Order Service                    | Yeni rezervasyon oluşturuldu |
| BOOKING_CANCELLED | Booking Service   | Order Service                    | Rezervasyon iptal edildi     |
| ORDER_COMPLETED   | Order Service     | - (Future: Notification Service) | Sipariş tamamlandı           |
| INVENTORY_UPDATED | Inventory Service | - (Future: Cache Service)        | Stok güncellendi             |

### Kafka Monitor

**Kafka UI:** http://localhost:8084

**Topic Detayları:**

```bash
# Topic listesini görüntüle
docker exec -it kafka-broker kafka-topics --bootstrap-server localhost:9092 --list

# booking topic mesajlarını izle
docker exec -it kafka-broker kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic booking \
  --from-beginning
```

---

## 🔐 Güvenlik

### Authentication & Authorization

#### JWT Token Structure

**Header:**

```json
{
  "alg": "RS256",
  "typ": "JWT",
  "kid": "key-id-12345"
}
```

**Payload:**

```json
{
  "exp": 1709638200,
  "iat": 1709637900,
  "jti": "jwt-id-uuid",
  "iss": "http://localhost:8091/realms/ticketing-security-realm",
  "sub": "user-uuid-12345",
  "typ": "Bearer",
  "azp": "ticketing-client",
  "realm_access": {
    "roles": ["ROLE_USER", "ROLE_ADMIN"]
  },
  "scope": "openid profile email",
  "preferred_username": "testuser",
  "email": "test@ticketify.com"
}
```

**Signature:**

```
RS256(base64UrlEncode(header) + "." + base64UrlEncode(payload), privateKey)
```

### Role-Based Access Control (RBAC)

| Endpoint                | Method          | Required Role | Description                |
| ----------------------- | --------------- | ------------- | -------------------------- |
| `/api/v1/inventory`     | GET             | Anonymous     | Stok görüntüleme           |
| `/api/v1/inventory`     | POST/PUT/DELETE | ROLE_ADMIN    | Stok yönetimi              |
| `/api/v1/bookings`      | GET             | ROLE_USER     | Rezervasyon görüntüleme    |
| `/api/v1/bookings`      | POST            | ROLE_USER     | Rezervasyon oluşturma      |
| `/api/v1/bookings/{id}` | DELETE          | ROLE_USER     | Kendi rezervasyonunu iptal |
| `/actuator/health`      | GET             | Anonymous     | Health check               |
| `/actuator/metrics`     | GET             | ROLE_ADMIN    | Metrics                    |

### Security Best Practices

✅ **JWT expiration:** 5 dakika (access token), 30 dakika (refresh token)  
✅ **HTTPS Only:** Production'da SSL/TLS zorunlu  
✅ **CORS:** Sadece güvenilir origin'lere izin  
✅ **Rate Limiting:** API Gateway seviyesinde  
✅ **SQL Injection:** Prepared statements (JPA)  
✅ **XSS Protection:** Request validation  
✅ **Secret Management:** Environment variables, Vault (önerilir)

---

## 🚀 Deployment

### Docker Compose ile Deployment

Tüm servisleri tek komutta başlatmak için:

```bash
# Infrastructure ve servisleri başlat
docker-compose up -d

# Logları takip et
docker-compose logs -f

# Servisleri durdur
docker-compose down

# Servis durumunu kontrol et
docker-compose ps
```

### Production Notları

- **Environment Variables:** Production'da hassas bilgileri `.env` dosyasında tutun
- **SSL/TLS:** HTTPS kullanımı zorunludur
- **Database Backup:** Düzenli yedekleme stratejisi oluşturun
- **Monitoring:** Production ortamında log aggregation ve monitoring sistemleri kurun
- **Scaling:** Kubernetes veya Docker Swarm ile horizontal scaling yapabilirsiniz

### Kubernetes Deployment (Opsiyonel)

Kubernetes için örnek manifest dosyaları oluşturabilirsiniz:

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: booking-service
spec:
  replicas: 3
  selector:
    matchLabels:
      app: booking-service
  template:
    metadata:
      labels:
        app: booking-service
    spec:
      containers:
        - name: booking-service
          image: ticketify/booking-service:latest
          ports:
            - containerPort: 8081
          env:
            - name: SPRING_DATASOURCE_URL
              valueFrom:
                secretKeyRef:
                  name: db-secret
                  key: url
            - name: SPRING_KAFKA_BOOTSTRAP_SERVERS
              value: "kafka-service:9092"
          resources:
            limits:
              memory: "512Mi"
              cpu: "500m"
            requests:
              memory: "256Mi"
              cpu: "250m"
```

---
