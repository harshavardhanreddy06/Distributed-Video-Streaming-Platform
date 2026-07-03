# 🎬 Distributed Video Streaming Platform

A production-grade, distributed video streaming backend built with **Spring Boot**, **Kafka**, **FFmpeg**, **MinIO**, **Redis**, **PostgreSQL**, and **Nginx**. Supports adaptive bitrate (HLS) streaming at 1080p, 720p, and 360p resolutions.

---

## 📐 Architecture Overview

```
┌─────────────┐     Upload       ┌──────────────┐     Kafka Event     ┌───────────────────┐
│   Client    │ ─────────────► │  video-api   │ ──────────────────► │ transcoder-worker │
│  (Postman/  │                 │ Spring Boot  │                     │   Spring Boot     │
│  Frontend)  │                 │  Port 8080   │                     │   + FFmpeg        │
└─────────────┘                 └──────────────┘                     └───────────────────┘
       │                               │                                       │
       │                               ▼                                       ▼
       │                        ┌────────────┐                         ┌─────────────┐
       │                        │ PostgreSQL  │◄────────────────────────│   MinIO     │
       │                        │  Port 5432  │  Status Update (READY)  │  Port 9000  │
       │                        └────────────┘                         └─────────────┘
       │                               │                                       │
       │       Fetch Video Chunks      ▼                                       │
       └──────────────────────► ┌────────────┐ ◄─────── Proxy ────────────────┘
                                │   Nginx    │
                                │  Port 80   │
                                └────────────┘
```

### Key Design Decisions
- **Nginx serves video directly** — Spring Boot is never involved in video delivery, so it never becomes a bottleneck.
- **Kafka decouples upload from transcoding** — Users get an instant response; FFmpeg runs in the background.
- **Redis caches video metadata** — Reduces PostgreSQL load for high-traffic videos.
- **MinIO as local S3** — Identical API to AWS S3; just change the endpoint URL for production.
- **HLS Adaptive Bitrate** — Video player automatically switches quality based on network speed.

---

## 🛠️ Tech Stack

| Component | Technology | Purpose |
|-----------|------------|---------|
| REST API | Spring Boot 3.2 + Java 21 | Video metadata, auth, upload URLs |
| Auth | Spring Security + JWT | Stateless authentication |
| Message Queue | Apache Kafka | Async video processing events |
| Transcoder | FFmpeg 8+ | Multi-resolution HLS encoding |
| Object Storage | MinIO (S3-compatible) | Raw and processed video files |
| Database | PostgreSQL 16 | User and video metadata |
| Cache | Redis 7 | Video metadata caching |
| Web Server | Nginx 1.25 | HLS segment delivery + caching |
| Migrations | Flyway | Version-controlled DB schema |
| Coordination | Zookeeper | Kafka cluster management |

---

## 📁 Project Structure

```
Distributed Video/
├── docker-compose.yml          # Spins up all infrastructure
├── nginx/
│   └── nginx.conf              # Nginx proxy + caching config
├── video-api/                  # Main Spring Boot REST API
│   ├── src/main/java/com/video/
│   │   ├── controller/         # REST endpoints
│   │   ├── service/            # Business logic
│   │   ├── repository/         # Spring Data JPA
│   │   ├── model/              # JPA Entities
│   │   ├── security/           # JWT Filter + Spring Security
│   │   ├── config/             # MinIO, Redis, Kafka config
│   │   ├── dto/                # Request/Response objects
│   │   ├── kafka/              # Kafka producers
│   │   └── exception/          # Global error handler
│   └── src/main/resources/
│       ├── application.yml     # App configuration
│       └── db/migration/       # Flyway SQL migrations
└── transcoder-worker/          # Background FFmpeg processor
    ├── src/main/java/com/transcoder/
    │   ├── kafka/              # @KafkaListener
    │   ├── service/            # FFmpeg + MinIO logic
    │   ├── repository/         # DB status updates
    │   └── config/             # MinIO config
    └── src/main/resources/
        └── application.yml
```

---

## 🚀 Getting Started

### Prerequisites

| Tool | Version | Install |
|------|---------|---------|
| Java | 21+ | `brew install openjdk@21` |
| Maven | 3.9+ | `brew install maven` |
| Docker | Latest | [docker.com](https://docker.com) |
| FFmpeg | 6+ | `brew install ffmpeg` |

### 1. Clone the repository

```bash
git clone https://github.com/YOUR_USERNAME/distributed-video.git
cd distributed-video
```

### 2. Start all infrastructure

```bash
docker compose up -d
```

This starts: PostgreSQL, Redis, Kafka, Zookeeper, MinIO, and Nginx.

Wait ~15 seconds for all services to become healthy:
```bash
docker ps  # All containers should show "healthy" or "Up"
```

### 3. Set JAVA_HOME (Mac)

```bash
export JAVA_HOME=/opt/homebrew/Cellar/openjdk@21/21.0.10/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
```

> **Tip:** Add these lines to `~/.zshrc` to make it permanent.

### 4. Start the Video API

```bash
cd video-api
mvn spring-boot:run
```

API will be available at `http://localhost:8080`

### 5. Start the Transcoder Worker

Open a new terminal:
```bash
cd transcoder-worker
mvn spring-boot:run
```

---

## 📡 API Reference

### Authentication

#### Register
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name": "Your Name", "email": "you@example.com", "password": "password123"}'
```

#### Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "you@example.com", "password": "password123"}'
```
Save the `token` from the response. Use it in all subsequent requests as:
`Authorization: Bearer <token>`

---

### Video Upload Flow

#### Step 1 — Initialize Upload
```bash
curl -X POST http://localhost:8080/api/videos/upload/init \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"title": "My Video", "description": "Test upload"}'
```
Response: `{ "videoId": 5, "presignedUrl": "http://..." }`

#### Step 2 — Upload file directly to MinIO
```bash
curl -X PUT "<presignedUrl>" \
  -H "Content-Type: video/mp4" \
  --upload-file /path/to/video.mp4
```

#### Step 3 — Notify API that upload is complete
```bash
curl -X POST http://localhost:8080/api/videos/upload/complete \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"videoId": 5}'
```
The transcoder worker will now process the video in the background.

#### Check Status
```bash
curl -X GET http://localhost:8080/api/videos/5 \
  -H "Authorization: Bearer <token>"
```
Status transitions: `UPLOADING` → `PROCESSING` → `READY` (or `FAILED`)

---

### Video Playback

Once status is `READY`, play in VLC or any HLS player:

```
# Adaptive (player picks quality automatically)
http://localhost/videos/<manifestUrl>

# Force specific quality
http://localhost/videos/processed/<videoId>/1080p/playlist.m3u8
http://localhost/videos/processed/<videoId>/720p/playlist.m3u8
http://localhost/videos/processed/<videoId>/360p/playlist.m3u8
```

**VLC:** Media → Open Network Stream → Paste URL → Play

---

## 🔄 How It Works (End-to-End)

```
1. User registers/logs in → gets JWT token

2. POST /api/videos/upload/init
   → Spring Boot creates DB record (status: UPLOADING)
   → Returns a MinIO presigned URL

3. Client uploads video directly to MinIO using presigned URL
   → Spring Boot is NOT involved (avoids bottleneck)

4. POST /api/videos/upload/complete
   → Spring Boot updates status to PROCESSING
   → Sends Kafka event: { videoId, rawFilePath }
   → Returns HTTP 202 immediately

5. transcoder-worker receives Kafka event
   → Downloads raw video from MinIO
   → Runs FFmpeg: creates 1080p, 720p, 360p HLS segments
   → Uploads all .ts and .m3u8 files to MinIO
   → Updates PostgreSQL status to READY

6. User fetches video metadata from Spring Boot API
   → API returns manifestUrl from DB (Redis cached)

7. Video player requests .m3u8 and .ts chunks from Nginx
   → Nginx proxies to MinIO and serves files
   → Spring Boot is NOT involved in playback
```

---

## 📊 Performance

Load tested with Apache Benchmark (`ab`):

```bash
ab -n 1000 -c 100 http://localhost/videos/processed/4/1080p/segment_000.ts
```

| Metric | Result |
|--------|--------|
| Concurrency Level | 100 users |
| Total Requests | 1,000 |
| Failed Requests | 0 |
| Requests/sec | ~91 |
| Throughput | ~1.2 Gbps |

---

## 🗄️ Infrastructure Ports

| Service | Port | Purpose |
|---------|------|---------|
| video-api | 8080 | REST API |
| Nginx | 80 | HLS Video Delivery |
| PostgreSQL | 5432 | Database |
| Redis | 6379 | Cache |
| Kafka | 9092 | Message Queue |
| Zookeeper | 2181 | Kafka Coordinator |
| MinIO API | 9000 | Object Storage |
| MinIO Console | 9001 | MinIO Web UI |

MinIO Web UI: `http://localhost:9001` (login: `minioadmin` / `minioadmin`)

---

## 🔧 Configuration

All configuration is in `application.yml` with environment variable overrides:

| Variable | Default | Description |
|----------|---------|-------------|
| `MINIO_URL` | `http://localhost:9000` | MinIO server URL |
| `MINIO_ACCESS_KEY` | `minioadmin` | MinIO access key |
| `MINIO_SECRET_KEY` | `minioadmin` | MinIO secret key |
| `JWT_SECRET` | (base64 key) | JWT signing secret |
| `JWT_EXPIRATION` | `86400000` | Token TTL (ms) |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/videodb` | DB URL |

---

## 📝 License

MIT License — feel free to use for learning and personal projects.

---

## 👤 Author

**Harsha Reddy**  
Built as a distributed systems learning project covering: microservices, event-driven architecture, adaptive video streaming, and high-performance infrastructure.
