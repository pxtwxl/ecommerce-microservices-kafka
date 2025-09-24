# ECommerce-Kafka Monorepo

This repository contains a Next.js frontend and multiple Spring Boot microservices wired together via Apache Kafka.

- Backend: `backend-microservices/` (order, product, wishlist, user, api-gateway, service-registry)
- Frontend: `frontend-nextjs/`
- Local Kafka stack: `docker-compose.kafka.yml`

## Tech Stack
- Java 21, Spring Boot 3.5, Spring Cloud 2025.x
- Apache Kafka (Bitnami images), Kafka UI
- Next.js 14 (TypeScript, Tailwind)
- Maven, Docker, Docker Compose

## Project Structure
```
ECommerce-Kafka/
├─ backend-microservices/
│  ├─ order-service/
│  ├─ product-service/
│  ├─ wishlist-service/
│  ├─ user-service/
│  ├─ api-gateway/
│  └─ service-registry/
├─ frontend-nextjs/
└─ docker-compose.kafka.yml
```

## Prerequisites
- Docker Engine and Docker Compose
- Java 21 + Maven 3.9.x
- Node.js 20 LTS + npm (for Next.js)

## Quick Start (Local)

### 1) Start Kafka + UI
In PowerShell:
```powershell
cd D:\Coding\ECommerce-Kafka
# Start Zookeeper, Kafka (PLAINTEXT), and Kafka UI
docker compose -f docker-compose.kafka.yml up -d
# Check status
docker compose -f docker-compose.kafka.yml ps
# Open UI: http://localhost:8085 (cluster name: local)
```
If Kafka errors with listener protocol mapping, ensure these environment vars exist under the `kafka` service:
- `KAFKA_CFG_LISTENER_SECURITY_PROTOCOL_MAP=PLAINTEXT:PLAINTEXT,PLAINTEXT_HOST:PLAINTEXT`
- `KAFKA_CFG_INTER_BROKER_LISTENER_NAME=PLAINTEXT`

Create topics (inside the container):
```powershell
# Create order topic (3 partitions, dev)
docker compose -f docker-compose.kafka.yml exec kafka \
  /opt/bitnami/kafka/bin/kafka-topics.sh \
  --create --topic order.created.v1 --bootstrap-server kafka:9093 \
  --partitions 3 --replication-factor 1
# Verify
docker compose -f docker-compose.kafka.yml exec kafka \
  /opt/bitnami/kafka/bin/kafka-topics.sh --list --bootstrap-server kafka:9093
```
Notes:
- Inside containers use `kafka:9093`.
- From Spring apps on your host use `localhost:9092`.

### 2) Build backend services
```powershell
cd backend-microservices\order-service && mvn -q -DskipTests package && cd ..\..\..
cd backend-microservices\product-service && mvn -q -DskipTests package && cd ..\..\..
cd backend-microservices\wishlist-service && mvn -q -DskipTests package && cd ..\..\..
cd backend-microservices\user-service && mvn -q -DskipTests package && cd ..\..\..
cd backend-microservices\api-gateway && mvn -q -DskipTests package && cd ..\..\..
cd backend-microservices\service-registry && mvn -q -DskipTests package && cd ..\..\..
```
Run any service:
```powershell
cd backend-microservices\order-service
mvn spring-boot:run
```

### 3) Run frontend (Next.js)
```powershell
cd frontend-nextjs
npm ci
npm run dev
# open http://localhost:3000
```

## Kafka Integration

### Producer (order-service)
Properties (`src/main/resources/application.properties`):
```properties
spring.application.name=order-service
spring.kafka.bootstrap-servers=localhost:9092
spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer
spring.kafka.producer.value-serializer=org.springframework.kafka.support.serializer.JsonSerializer
spring.kafka.producer.properties.spring.json.add.type.headers=false
```
Topic bean (dev convenience):
```java
@org.springframework.context.annotation.Configuration
public class KafkaTopicsConfig {
  public static final String ORDER_CREATED_TOPIC = "order.created.v1";
  @org.springframework.context.annotation.Bean
  public org.apache.kafka.clients.admin.NewTopic orderCreatedTopic() {
    return org.springframework.kafka.config.TopicBuilder
      .name(ORDER_CREATED_TOPIC).partitions(3).replicas(1).build();
  }
}
```
Publisher example:
```java
@org.springframework.stereotype.Service
public class OrderEventPublisher {
  private final org.springframework.kafka.core.KafkaTemplate<String, OrderCreatedEvent> template;
  public OrderEventPublisher(org.springframework.kafka.core.KafkaTemplate<String, OrderCreatedEvent> template) { this.template = template; }
  public void publish(OrderCreatedEvent event) {
    template.send(KafkaTopicsConfig.ORDER_CREATED_TOPIC, String.valueOf(event.getOrderId()), event);
  }
}
```

### Consumer (product-service)
Properties:
```properties
spring.application.name=product-service
spring.kafka.bootstrap-servers=localhost:9092
spring.kafka.consumer.group-id=${spring.application.name}-group
spring.kafka.consumer.auto-offset-reset=earliest
spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.JsonDeserializer
spring.kafka.consumer.properties.spring.json.trusted.packages=*
# Producer disabled type headers => set default type to consumer DTO
spring.kafka.consumer.properties.spring.json.value.default.type=com.patwal.ecommerce.product_service.model.OrderCreatedEvent
spring.kafka.listener.missing-topics-fatal=false
```
Listener + stock decrement (sketch):
```java
@org.springframework.stereotype.Service
public class OrderEventListener {
  private final ProductService productService;
  public OrderEventListener(ProductService productService) { this.productService = productService; }
  @org.springframework.kafka.annotation.KafkaListener(topics = "order.created.v1")
  public void onOrderCreated(OrderCreatedEvent event) {
    var reservations = event.getItems().stream()
      .map(i -> new ProductService.StockReservationRequest(i.getProductId(), i.getQuantity(), String.valueOf(event.getOrderId())))
      .toList();
    productService.reserveStockForOrder(reservations);
  }
}
```

## Wishlist API Notes
- Delete by wishlist entry id: `DELETE /api/wishlist/{wishlistId}`
- Delete by product id: `DELETE /api/wishlist/by-product/{productId}`
- Include `Authorization: Bearer <token>` header from the frontend.

## Troubleshooting
- Kafka error “No security protocol defined for listener PLAINTEXT_HOST” → ensure `LISTENER_SECURITY_PROTOCOL_MAP` and `INTER_BROKER_LISTENER_NAME` are set.
- `product-service` fails with `internalKafkaListenerEndpointRegistry` → set `spring.kafka.consumer.properties.spring.json.value.default.type` to the consumer DTO FQN; ensure topic exists or `spring.kafka.listener.missing-topics-fatal=false`.
- No messages seen → verify topic name, bootstrap servers, and DTO field parity.
- Wishlist delete 400 → ensure correct route (`/by-product/{productId}`) and token present.

## Deploying on AWS Free Tier (single EC2)
1) Provision EC2 Ubuntu 22.04 (t3.micro); open SG ports 22, 80, 443 only.
2) Install Docker/Compose, Nginx, Certbot.
3) Clone repo on EC2.
4) Start `docker-compose.kafka.yml`; run services (compose or `mvn spring-boot:run`).
5) Nginx reverse proxy to `api-gateway` (port 8080) and get TLS via Certbot.
6) Frontend on Vercel or run on EC2 (port 3000) behind Nginx.
7) Keep Kafka private (do not expose 9092/9093).

## Push to GitHub
```powershell
cd D:\Coding\ECommerce-Kafka
git init
git add .
git commit -m "Initial commit: ECommerce-Kafka"
git remote add origin https://github.com/<you>/ECommerce-Kafka.git
git branch -M main
git push -u origin main
```

## License
MIT (or your choice). Update as needed.
