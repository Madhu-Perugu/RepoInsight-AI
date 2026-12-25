# Changelog

All notable changes to **RepoInsight AI** will be documented in this file.

## [1.1.0] - 2026-12-25

### Added
- **Frontend Citations Viewer**: Expandable code chunk citations (file path, chunk index, similarity score, snippet) in the **RAG Q&A** tab.
- **Frontend File Analysis Tab**: Dedicated UI for single-file AI bug and improvement analysis (`POST /api/v1/repositories/{owner}/{repo}/analyze`).
- **Automated Release Workflow**: `.github/workflows/release.yml` to verify tests, package the Spring Boot JAR, and publish GitHub Releases on `v*` tag pushes.

## [1.0.0] - 2026-12-24

### Added
- Java 25 + Spring Boot 4.1.3 REST backend with OpenAPI 3 / Swagger UI and Spring Boot Actuator.
- GitHub REST API v3 client with Caffeine caching and per-IP fixed-window rate limiting.
- OmniRoute / Gemini OpenAI-compatible chat completions and embeddings integration.
- PostgreSQL 17 + `pgvector` persistence (`repositories`, `code_chunks` with HNSW cosine index, `indexing_jobs`).
- Synchronous and Java 25 virtual-thread asynchronous repository indexing with persistent job tracking.
- Semantic code search (`/search`), RAG Q&A (`/ask`), repository-wide audit reports (`/audit`), and Pull Request diff reviews (`/pulls/{num}/review`).
- GitHub webhook listener (`/api/v1/webhooks/github`) with HMAC-SHA256 verification for `push` auto-indexing and `pull_request` auto-review/commenting.
- CORS configuration and optional `X-API-Key` authentication filter.
- React 19 + Vite 6 web dashboard with Markdown rendering, Vitest tests, Nginx container, and 3-service Docker Compose stack.
