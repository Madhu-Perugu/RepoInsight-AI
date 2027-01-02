# RepoInsight AI

AI-powered GitHub repository intelligence platform built with **Java 25**, **Spring Boot 4**, **PostgreSQL + pgvector**, and **OmniRoute / Google Gemini**.

---

## Features

- **GitHub Repository Ingestion**: Fetch repository metadata, recursive file trees, and raw source files via the GitHub REST API v3.
- **Chunking & Embeddings Pipeline**: Filter indexable source/config files, split into overlapping chunks, generate vector embeddings, and persist in PostgreSQL + `pgvector`.
- **Semantic Code Search & RAG Q&A**: Query indexed repositories using cosine similarity search (`<=>`) and answer architecture/code questions grounded in retrieved code snippets.
- **On-Demand File Analysis**: Analyze any individual file in a repository for bugs, edge cases, and improvements.
- **Repository-Wide Audit Reports**: Generate structured `FULL`, `ARCHITECTURE`, `BUGS`, or `IMPROVEMENTS` reports across representative repository chunks.
- **Index Management**: List indexed repositories, check chunk counts/status, and remove stale indexes.

---

## Tech Stack

- **Java 25** & **Spring Boot 4.1.3** (`spring-boot-starter-webmvc`, `spring-boot-starter-restclient`, `spring-boot-starter-validation`, `spring-boot-starter-jdbc`)
- **PostgreSQL 17 + pgvector** (`HNSW` cosine index on `vector(768)`)
- **OmniRoute / Gemini** (OpenAI-compatible `/chat/completions` and `/embeddings`)
- **Maven 3.9+**

---

## Quick Start

### 1. Run the Full Stack with Docker Compose (Recommended)
```bash
docker compose up --build -d
```
This starts **PostgreSQL 17 + pgvector**, the **RepoInsight AI** backend on `http://localhost:8080`, and the **React Web Dashboard** on `http://localhost:3000`.

To run only PostgreSQL in Docker and the backend locally via Maven:
```bash
docker compose up -d postgres
```

### 2. Configure Environment Variables (Optional)
| Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/repoinsight` | PostgreSQL JDBC URL |
| `DB_USER` | `repoinsight` | Database username |
| `DB_PASSWORD` | `repoinsight` | Database password |
| `DB_INIT_MODE` | `always` | SQL schema initialization (`always` / `never`) |
| `GITHUB_TOKEN` | *(empty)* | GitHub PAT for higher rate limits / private repos |
| `GITHUB_WEBHOOK_SECRET` | *(empty)* | HMAC-SHA256 secret for verifying GitHub webhooks |
| `AI_BASE_URL` | `http://localhost:20128/v1` | OmniRoute or OpenAI-compatible Gemini base URL |
| `AI_API_KEY` | *(empty)* | API key for the AI gateway (if required) |
| `AI_MODEL` | `gemini-2.5-flash` | Chat completion model |
| `AI_EMBEDDING_MODEL` | `text-embedding-004` | Embedding model |
| `APP_API_KEY` | *(empty)* | Optional API key (`X-API-Key` or `Bearer`) to protect `/api/v1/**` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | Comma-separated allowed CORS origins |
| `RATE_LIMIT_ENABLED` | `true` | Enable per-IP rate limiting on `/api/**` |
| `RATE_LIMIT_RPM` | `60` | Max requests per minute per client IP |

### 3. Run Tests & Start the Application
```bash
mvn test
mvn spring-boot:run
```

### 4. Start the Web Dashboard (Optional)
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173` (proxies `/api` and `/actuator` to `http://localhost:8080`).

---

## REST API Reference

Base URL: `http://localhost:8080/api/v1`

Interactive API docs (Swagger UI): `http://localhost:8080/swagger-ui.html` (OpenAPI spec at `/v3/api-docs`).

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/health` | Application liveness status |
| `GET` | `/actuator/health` *(root)* | Spring Boot Actuator health & readiness probes (`db`, `omniroute`) |
| `GET` | `/actuator/metrics` *(root)* | JVM, HTTP, and JDBC metrics |
| `GET` | `/repositories/{owner}/{repo}` | Fetch live GitHub metadata & file tree |
| `GET` | `/repositories/{owner}/{repo}/files?path=...` | Fetch raw file content from GitHub |
| `POST` | `/repositories/{owner}/{repo}/analyze` | Analyze a single file via OmniRoute/Gemini |
| `POST` | `/repositories/{owner}/{repo}/index` | Index, chunk, and embed a repository |
| `POST` | `/repositories/{owner}/{repo}/index/async` | Queue an asynchronous indexing job (`202 Accepted`) |
| `GET` | `/index-jobs` | List all asynchronous indexing jobs |
| `GET` | `/index-jobs/{jobId}` | Check status/result of an indexing job |
| `GET` | `/repositories` | List all indexed repositories |
| `GET` | `/repositories/{owner}/{repo}/status` | Check index status and chunk count |
| `DELETE` | `/repositories/{owner}/{repo}` | Delete an indexed repository and its chunks |
| `GET` | `/repositories/{owner}/{repo}/search?query=...&topK=5` | Semantic code search over indexed chunks |
| `POST` | `/repositories/{owner}/{repo}/ask` | Ask a RAG question grounded in indexed code |
| `POST` | `/repositories/{owner}/{repo}/ask/stream` | Stream a RAG answer via Server-Sent Events (SSE) |
| `POST` | `/repositories/{owner}/{repo}/audit` | Generate a repository-wide audit report |
| `POST` | `/repositories/{owner}/{repo}/pulls/{pullNumber}/review` | AI code review of a GitHub Pull Request's diffs |
| `POST` | `/repositories/{owner}/{repo}/compare` | Compare two branches/tags/commits and generate an AI changelog |
| `GET` | `/repositories/{owner}/{repo}/stack` | Detect tech-stack ecosystems and parse manifest dependencies |
| `GET` | `/history` | List saved AI analyses, audits, PR reviews, and Q&A |
| `DELETE` | `/history/{id}` | Delete a saved history entry |
| `POST` | `/webhooks/github` | GitHub webhook listener (`ping`, `push` auto-re-index, `pull_request` auto-review) |

### Example Workflow
```bash
# 1. Index a repository
curl -X POST http://localhost:8080/api/v1/repositories/octocat/Hello-World/index \
  -H "Content-Type: application/json" \
  -d '{"maxFiles": 30, "generateEmbeddings": true}'

# 2. Ask an architecture or code question (RAG)
curl -X POST http://localhost:8080/api/v1/repositories/octocat/Hello-World/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "What does this repository do?", "topK": 5}'

# 3. Generate a full architecture & bug audit report
curl -X POST http://localhost:8080/api/v1/repositories/octocat/Hello-World/audit \
  -H "Content-Type: application/json" \
  -d '{"focus": "FULL", "maxChunks": 15}'
```
