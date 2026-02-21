# Asynchronous Video Processing API with FFmpeg Orchestration

This project implements a fully containerized asynchronous video processing system with:

- `api`: Spring Boot HTTP API for uploads and job status.
- `worker`: Spring Boot background consumer that processes jobs with FFmpeg.
- `db`: PostgreSQL for job persistence.
- `queue`: Redis list-based job queue.

The system is designed so uploads return immediately (`202 Accepted`) while processing runs in the worker.

## Features

- Asynchronous upload workflow via Redis queue.
- PostgreSQL job tracking (`processing_jobs` table).
- FFmpeg processing pipeline per job:
1. Thumbnail extraction (`640x360`, at second `00:00:02`).
2. Audio extraction (`MP3`).
3. Video transcode to `480p`.
- Deterministic output directory per job:
1. `processed_media/<jobId>/thumbnail.jpg`
2. `processed_media/<jobId>/audio.mp3`
3. `processed_media/<jobId>/video_480p.mp4`
- Health endpoint: `GET /health`.
- Dockerized API and worker with healthchecks and shared media mounts.

## Tech Stack

- Java 21
- Spring Boot 4
- Spring Data JPA (PostgreSQL)
- Spring Data Redis
- SQL init migration script
- Docker + Docker Compose
- FFmpeg

## API Endpoints

### `GET /health`

Response:

```json
{
  "status": "ok"
}
```

### `POST /api/videos`

Accepts `multipart/form-data` with file field `video`.

Behavior:

- Saves the uploaded file under `uploads/<jobId>/`.
- Creates a `pending` job in PostgreSQL.
- Pushes a queue message to Redis.
- Returns immediately with `202 Accepted`.

Example response:

```json
{
  "jobId": "0fcb85f3-f2ab-45b8-a757-ff81344f4fda",
  "status": "pending",
  "originalFilename": "sample.mp4"
}
```

### `GET /api/videos/{jobId}`

- Returns current job state for all statuses.
- Includes `processedFiles` only when status is `completed`.

Example (completed):

```json
{
  "jobId": "0fcb85f3-f2ab-45b8-a757-ff81344f4fda",
  "status": "completed",
  "originalFilename": "sample.mp4",
  "processedFiles": {
    "thumbnail": "/processed_media/0fcb85f3-f2ab-45b8-a757-ff81344f4fda/thumbnail.jpg",
    "audio": "/processed_media/0fcb85f3-f2ab-45b8-a757-ff81344f4fda/audio.mp3",
    "video_480p": "/processed_media/0fcb85f3-f2ab-45b8-a757-ff81344f4fda/video_480p.mp4"
  }
}
```

## Database Schema

Schema init script creates:

Table: `processing_jobs`

- `id UUID PRIMARY KEY`
- `original_filename VARCHAR(255) NOT NULL`
- `status VARCHAR(50) NOT NULL CHECK (status IN ('pending', 'processing', 'completed', 'failed', 'partial_failure'))`
- `created_at TIMESTAMP NOT NULL DEFAULT NOW()`

## Job Status Lifecycle

- `pending`: created by API and queued.
- `processing`: worker started processing.
- `completed`: all FFmpeg steps succeeded with non-empty files.
- `partial_failure`: one or more FFmpeg steps failed, at least one succeeded.
- `failed`: all steps failed or unrecoverable error occurred.

## Project Structure

```text
.
├── Dockerfile
├── docker-compose.yml
├── .env.example
├── src/
├── uploads/             # runtime bind mount, gitignored
└── processed_media/     # runtime bind mount, gitignored
```

## Environment Variables

Defined in `.env.example`:

- `DATABASE_URL`
- `REDIS_URL`
- `API_PORT`
- `DATABASE_USERNAME`
- `DATABASE_PASSWORD`
- `POSTGRES_USER`
- `POSTGRES_PASSWORD`
- `POSTGRES_DB`
- `JOB_QUEUE_NAME`
- `FFMPEG_TIMEOUT_SECONDS`
- `QUEUE_POLL_TIMEOUT_SECONDS`

## Run with Docker

1. Copy `.env.example` to `.env` if you want custom values.
2. Start all services:

```bash
docker-compose up --build
```

3. Verify health:

```bash
curl http://localhost:3000/health
```

## Manual Verification Checklist

1. Ensure `api`, `worker`, `db`, `queue` containers become healthy.
2. Upload a small test video:

```bash
curl -X POST http://localhost:3000/api/videos \
  -F "video=@sample.mp4"
```

3. Poll status:

```bash
curl http://localhost:3000/api/videos/<jobId>
```

4. Confirm status transitions: `pending -> processing -> completed` (or failure states).
5. Confirm generated files exist and are non-zero under `processed_media/<jobId>/`.

## Local Development (without Docker)

Requires local PostgreSQL, Redis, and FFmpeg.

Run:

```bash
./mvnw spring-boot:run
```

Enable worker in local mode with:

```bash
WORKER_ENABLED=true ./mvnw spring-boot:run
```
