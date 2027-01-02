# Changelog

All notable changes to **RepoInsight AI** will be documented in this file.

## [1.4.0] - 2027-01-02

### Added
- **Incremental SHA-Based Re-Indexing**: Tracks commit SHAs per repository and branch to skip redundant full re-indexing when unchanged.
- **Tech-Stack & Dependency Analyzer**: Detects languages, frameworks, build tools, and dependencies across repository manifests.
- **Scheduled Retention Cleanup**: Added `RetentionCleanupService` and `app.retention.*` configuration properties to automatically prune expired `COMPLETED`/`FAILED` indexing jobs and old analysis history entries.

## [1.3.0] - 2026-12-30

### Added
- **Saved Analysis History**: Persisted `analysis_history` table in PostgreSQL with `GET /api/v1/history`, `DELETE /api/v1/history/{id}`, automatic recording across File Analysis, Audit, PR Review, and RAG Q&A, plus a **History** tab in the React UI.
- **Branch & Release Comparison**: `POST /api/v1/repositories/{owner}/{repo}/compare` and a **Compare Refs** tab to generate AI changelogs and risk summaries between any two branches, tags, or commits.
- **Language-Aware Code Chunking**: `CodeChunker` now splits Java, Kotlin, Python, JS/TS, Go, and C# files along class/method/function boundaries before falling back to overlapping line windows.
- **Live Smoke Test Script**: Added `scripts/smoke-test.ps1` for one-command end-to-end verification against a running stack.

## [1.2.0] - 2026-12-29

### Added
- **Interactive File Browser**: Two-pane repository file tree browser in the React dashboard with live path filtering, raw source preview, and one-click **"Analyze with AI →"** navigation.
- **Markdown Report Export**: Download **File Analysis**, **Audit Report**, and **PR Review** outputs directly as `.md` files from the UI.
- **Multi-Branch Indexing**: Store, query, audit, and delete multiple branches per repository independently (`UNIQUE (full_name, default_branch)`).
- **Streaming AI Responses (SSE)**: Real-time Server-Sent Events streaming for RAG Q&A via `POST /api/v1/repositories/{owner}/{repo}/ask/stream` and an optional **Stream (SSE)** toggle in the UI.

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
