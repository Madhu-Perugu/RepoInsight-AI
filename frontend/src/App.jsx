import React, { useEffect, useState } from 'react';
import ReactMarkdown from 'react-markdown';
import { api } from './api.js';
import { downloadMarkdown } from './download.js';

const TABS = [
  { id: 'overview', label: 'Repositories & Index' },
  { id: 'browse', label: 'File Browser' },
  { id: 'ask', label: 'RAG Q&A' },
  { id: 'search', label: 'Semantic Search' },
  { id: 'file', label: 'File Analysis' },
  { id: 'audit', label: 'Audit Report' },
  { id: 'pr', label: 'PR Review' },
  { id: 'compare', label: 'Compare Refs' },
  { id: 'jobs', label: 'Indexing Jobs' },
  { id: 'history', label: 'History' }
];

export default function App() {
  const [tab, setTab] = useState('overview');
  const [owner, setOwner] = useState('octocat');
  const [repo, setRepo] = useState('Hello-World');
  const [apiKey, setApiKey] = useState('');
  const [health, setHealth] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const [repos, setRepos] = useState([]);
  const [jobs, setJobs] = useState([]);
  const [maxFiles, setMaxFiles] = useState(30);
  const [generateEmbeddings, setGenerateEmbeddings] = useState(true);

  const [question, setQuestion] = useState('');
  const [streamQa, setStreamQa] = useState(false);
  const [qaResult, setQaResult] = useState(null);

  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState([]);

  const [browseBranch, setBrowseBranch] = useState('');
  const [repoTree, setRepoTree] = useState(null);
  const [fileFilter, setFileFilter] = useState('');
  const [selectedFile, setSelectedFile] = useState(null);

  const [filePath, setFilePath] = useState('');
  const [fileRef, setFileRef] = useState('');
  const [fileQuestion, setFileQuestion] = useState('');
  const [fileResult, setFileResult] = useState(null);

  const [auditFocus, setAuditFocus] = useState('FULL');
  const [auditResult, setAuditResult] = useState(null);

  const [prNumber, setPrNumber] = useState('1');
  const [prFocus, setPrFocus] = useState('');
  const [prResult, setPrResult] = useState(null);

  const [compareBase, setCompareBase] = useState('v1.0.0');
  const [compareHead, setCompareHead] = useState('main');
  const [compareResult, setCompareResult] = useState(null);

  const [history, setHistory] = useState([]);

  useEffect(() => {
    api.health().then(() => setHealth('UP')).catch(() => setHealth('DOWN'));
  }, []);

  async function runAction(fn) {
    setError('');
    setLoading(true);
    try {
      await fn();
    } catch (err) {
      setError(err.message || 'Unexpected error');
    } finally {
      setLoading(false);
    }
  }

  const loadRepos = () => runAction(async () => setRepos(await api.listRepositories(apiKey)));
  const loadJobs = () => runAction(async () => setJobs(await api.listJobs(apiKey)));
  const loadHistory = () => runAction(async () => setHistory(await api.listHistory('', apiKey)));

  useEffect(() => {
    if (tab === 'overview') loadRepos();
    if (tab === 'jobs') loadJobs();
    if (tab === 'history') loadHistory();
  }, [tab]);

  return (
    <div className="layout">
      <aside className="sidebar">
        <div className="brand">
          RepoInsight <span>AI</span>
        </div>
        {TABS.map((item) => (
          <button
            key={item.id}
            className={`nav-btn ${tab === item.id ? 'active' : ''}`}
            onClick={() => {
              setError('');
              setTab(item.id);
            }}
          >
            {item.label}
          </button>
        ))}
      </aside>

      <div className="main">
        <header className="topbar">
          <div className="repo-inputs">
            <input value={owner} onChange={(e) => setOwner(e.target.value)} placeholder="owner" />
            <span className="muted">/</span>
            <input value={repo} onChange={(e) => setRepo(e.target.value)} placeholder="repository" />
            <input
              type="password"
              value={apiKey}
              onChange={(e) => setApiKey(e.target.value)}
              placeholder="Optional X-API-Key"
            />
          </div>
          <span className={`pill ${health === 'UP' ? 'up' : 'down'}`}>
            Backend: {health || '...'}
          </span>
        </header>

        <main className="content">
          {error && <div className="error-box">{error}</div>}

          {tab === 'overview' && (
            <>
              <section className="card">
                <h2>Index Repository (Async)</h2>
                <div className="row">
                  <label className="muted">
                    Max files:{' '}
                    <input
                      type="number"
                      min="1"
                      max="200"
                      value={maxFiles}
                      onChange={(e) => setMaxFiles(Number(e.target.value))}
                      style={{ width: 90 }}
                    />
                  </label>
                  <label className="muted row">
                    <input
                      type="checkbox"
                      checked={generateEmbeddings}
                      onChange={(e) => setGenerateEmbeddings(e.target.checked)}
                    />
                    Generate embeddings
                  </label>
                  <button
                    className="btn"
                    disabled={loading}
                    onClick={() =>
                      runAction(async () => {
                        await api.indexRepositoryAsync(
                          owner,
                          repo,
                          { maxFiles, generateEmbeddings },
                          apiKey
                        );
                        setTab('jobs');
                      })
                    }
                  >
                    Queue Indexing Job
                  </button>
                </div>
              </section>

              <section className="card">
                <div className="row" style={{ justifyContent: 'space-between', marginBottom: 12 }}>
                  <h2 style={{ margin: 0 }}>Indexed Repositories</h2>
                  <button className="btn btn-secondary" onClick={loadRepos} disabled={loading}>
                    Refresh
                  </button>
                </div>
                {repos.length === 0 ? (
                  <p className="muted">No indexed repositories yet.</p>
                ) : (
                  <table>
                    <thead>
                      <tr>
                        <th>Repository</th>
                        <th>Branch</th>
                        <th>Language</th>
                        <th>Chunks</th>
                        <th></th>
                      </tr>
                    </thead>
                    <tbody>
                      {repos.map((item) => (
                        <tr key={item.fullName}>
                          <td>{item.fullName}</td>
                          <td>{item.defaultBranch}</td>
                          <td>{item.language || '—'}</td>
                          <td>{item.chunkCount}</td>
                          <td>
                            <button
                              className="btn btn-danger"
                              onClick={() =>
                                runAction(async () => {
                                  const [o, r] = item.fullName.split('/');
                                  await api.deleteRepository(o, r, apiKey);
                                  setRepos(await api.listRepositories(apiKey));
                                })
                              }
                            >
                              Delete
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </section>
            </>
          )}

          {tab === 'browse' && (
            <section className="card">
              <h2>Repository File Browser</h2>
              <div className="row">
                <input
                  value={browseBranch}
                  onChange={(e) => setBrowseBranch(e.target.value)}
                  placeholder="Optional branch (defaults to repo default)"
                />
                <button
                  className="btn"
                  disabled={loading}
                  onClick={() =>
                    runAction(async () => {
                      setSelectedFile(null);
                      setRepoTree(await api.getRepositoryTree(owner, repo, browseBranch, apiKey));
                    })
                  }
                >
                  Load File Tree
                </button>
                {repoTree && (
                  <input
                    style={{ flex: 1 }}
                    value={fileFilter}
                    onChange={(e) => setFileFilter(e.target.value)}
                    placeholder="Filter files..."
                  />
                )}
              </div>

              {repoTree && (
                <>
                  <div className="muted" style={{ marginTop: 10 }}>
                    {repoTree.fullName} ({repoTree.branch}) • {repoTree.language || 'Unknown'} • ★{' '}
                    {repoTree.stars} • {repoTree.fileCount} files
                  </div>
                  <div className="browser-grid">
                    <div className="file-list">
                      {(repoTree.files || [])
                        .filter((f) => f.toLowerCase().includes(fileFilter.toLowerCase()))
                        .map((path) => (
                          <button
                            key={path}
                            className={`file-item ${selectedFile?.path === path ? 'active' : ''}`}
                            title={path}
                            onClick={() =>
                              runAction(async () =>
                                setSelectedFile(
                                  await api.getFileContent(owner, repo, path, repoTree.branch, apiKey)
                                )
                              )
                            }
                          >
                            {path}
                          </button>
                        ))}
                    </div>
                    <div>
                      {selectedFile ? (
                        <>
                          <div
                            className="row"
                            style={{ justifyContent: 'space-between', marginBottom: 8 }}
                          >
                            <span className="muted">{selectedFile.path}</span>
                            <button
                              className="btn"
                              onClick={() => {
                                setFilePath(selectedFile.path);
                                setFileRef(repoTree.branch || '');
                                setFileResult(null);
                                setTab('file');
                              }}
                            >
                              Analyze with AI →
                            </button>
                          </div>
                          <div className="pre" style={{ maxHeight: 420, overflowY: 'auto' }}>
                            {selectedFile.content}
                          </div>
                        </>
                      ) : (
                        <div className="muted">Select a file on the left to inspect its source.</div>
                      )}
                    </div>
                  </div>
                </>
              )}
            </section>
          )}

          {tab === 'ask' && (
            <section className="card">
              <h2>Ask the Repository (RAG)</h2>
              <textarea
                placeholder="Ask an architecture, bug, or behavior question..."
                value={question}
                onChange={(e) => setQuestion(e.target.value)}
              />
              <div className="row" style={{ marginTop: 12 }}>
                <label className="muted row">
                  <input
                    type="checkbox"
                    checked={streamQa}
                    onChange={(e) => setStreamQa(e.target.checked)}
                  />
                  Stream (SSE)
                </label>
                <button
                  className="btn"
                  disabled={loading || !question.trim()}
                  onClick={() =>
                    runAction(async () => {
                      if (!streamQa) {
                        setQaResult(await api.ask(owner, repo, { question, topK: 5 }, apiKey));
                        return;
                      }
                      setQaResult({ model: 'streaming', answer: '', references: [] });
                      await api.askStream(owner, repo, { question, topK: 5 }, apiKey, {
                        onReferences: (refs) =>
                          setQaResult((prev) => ({ ...(prev || {}), references: refs })),
                        onToken: (token) =>
                          setQaResult((prev) => ({
                            ...(prev || {}),
                            answer: (prev?.answer || '') + token
                          }))
                      });
                    })
                  }
                >
                  Ask RepoInsight AI
                </button>
              </div>
              {qaResult && (
                <div style={{ marginTop: 16 }}>
                  <div className="muted" style={{ marginBottom: 6 }}>
                    Model: {qaResult.model} • References: {qaResult.references?.length || 0}
                  </div>
                  <div className="markdown">
                    <ReactMarkdown>{qaResult.answer || ''}</ReactMarkdown>
                  </div>
                  {qaResult.references?.length > 0 && (
                    <div style={{ marginTop: 14 }}>
                      <div className="muted" style={{ marginBottom: 6 }}>
                        Cited Code Chunks
                      </div>
                      {qaResult.references.map((ref, idx) => (
                        <details key={`${ref.filePath}-${ref.chunkIndex}-${idx}`} className="citation">
                          <summary>
                            {ref.filePath} (chunk {ref.chunkIndex}) — similarity{' '}
                            {ref.similarity != null ? ref.similarity.toFixed(3) : 'n/a'}
                          </summary>
                          <div className="pre" style={{ marginTop: 8 }}>
                            {ref.content}
                          </div>
                        </details>
                      ))}
                    </div>
                  )}
                </div>
              )}
            </section>
          )}

          {tab === 'search' && (
            <section className="card">
              <h2>Semantic Code Search</h2>
              <div className="row">
                <input
                  style={{ flex: 1 }}
                  placeholder="Describe the code or concept you want to find..."
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                />
                <button
                  className="btn"
                  disabled={loading || !searchQuery.trim()}
                  onClick={() =>
                    runAction(async () =>
                      setSearchResults(await api.search(owner, repo, searchQuery, 5, apiKey))
                    )
                  }
                >
                  Search
                </button>
              </div>
              {searchResults.map((ref, idx) => (
                <div key={`${ref.filePath}-${ref.chunkIndex}-${idx}`} style={{ marginTop: 14 }}>
                  <div className="muted" style={{ marginBottom: 4 }}>
                    {ref.filePath} (chunk {ref.chunkIndex}) — similarity{' '}
                    {ref.similarity != null ? ref.similarity.toFixed(3) : 'n/a'}
                  </div>
                  <div className="pre">{ref.content}</div>
                </div>
              ))}
            </section>
          )}

          {tab === 'file' && (
            <section className="card">
              <h2>Single-File AI Analysis</h2>
              <div className="row" style={{ marginBottom: 10 }}>
                <input
                  style={{ flex: 2 }}
                  placeholder="File path (e.g., src/main/java/com/repoinsight/RepoInsightApplication.java)"
                  value={filePath}
                  onChange={(e) => setFilePath(e.target.value)}
                />
                <input
                  style={{ flex: 1 }}
                  placeholder="Optional ref (branch or SHA)"
                  value={fileRef}
                  onChange={(e) => setFileRef(e.target.value)}
                />
              </div>
              <textarea
                placeholder="Optional question (leave blank for full bug & improvement review)"
                value={fileQuestion}
                onChange={(e) => setFileQuestion(e.target.value)}
              />
              <div className="row" style={{ marginTop: 12 }}>
                <button
                  className="btn"
                  disabled={loading || !filePath.trim()}
                  onClick={() =>
                    runAction(async () =>
                      setFileResult(
                        await api.analyzeFile(
                          owner,
                          repo,
                          {
                            path: filePath.trim(),
                            ref: fileRef.trim() || null,
                            question: fileQuestion.trim() || null
                          },
                          apiKey
                        )
                      )
                    )
                  }
                >
                  Analyze File
                </button>
              </div>
              {fileResult && (
                <div style={{ marginTop: 16 }}>
                  <div className="row" style={{ justifyContent: 'space-between', marginBottom: 6 }}>
                    <span className="muted">
                      {fileResult.path} • Model: {fileResult.model}
                    </span>
                    <button
                      className="btn btn-secondary"
                      onClick={() =>
                        downloadMarkdown(
                          `${repo}-file-analysis.md`,
                          `# File Analysis: ${fileResult.path}\n\n${fileResult.analysis || ''}`
                        )
                      }
                    >
                      Export .md
                    </button>
                  </div>
                  <div className="markdown">
                    <ReactMarkdown>{fileResult.analysis || ''}</ReactMarkdown>
                  </div>
                </div>
              )}
            </section>
          )}

          {tab === 'audit' && (
            <section className="card">
              <h2>Repository Audit Report</h2>
              <div className="row">
                <select value={auditFocus} onChange={(e) => setAuditFocus(e.target.value)}>
                  <option value="FULL">FULL</option>
                  <option value="ARCHITECTURE">ARCHITECTURE</option>
                  <option value="BUGS">BUGS</option>
                  <option value="IMPROVEMENTS">IMPROVEMENTS</option>
                </select>
                <button
                  className="btn"
                  disabled={loading}
                  onClick={() =>
                    runAction(async () =>
                      setAuditResult(
                        await api.audit(owner, repo, { focus: auditFocus, maxChunks: 15 }, apiKey)
                      )
                    )
                  }
                >
                  Generate Audit
                </button>
              </div>
              {auditResult && (
                <div style={{ marginTop: 16 }}>
                  <div className="row" style={{ justifyContent: 'space-between', marginBottom: 6 }}>
                    <span className="muted">
                      {auditResult.focus} • {auditResult.chunksAnalyzed} chunks across{' '}
                      {auditResult.analyzedFiles?.length || 0} files
                    </span>
                    <button
                      className="btn btn-secondary"
                      onClick={() =>
                        downloadMarkdown(
                          `${repo}-audit-${auditResult.focus.toLowerCase()}.md`,
                          `# ${auditResult.repository} (${auditResult.focus} Audit)\n\n${auditResult.report || ''}`
                        )
                      }
                    >
                      Export .md
                    </button>
                  </div>
                  <div className="markdown">
                    <ReactMarkdown>{auditResult.report || ''}</ReactMarkdown>
                  </div>
                </div>
              )}
            </section>
          )}

          {tab === 'pr' && (
            <section className="card">
              <h2>Pull Request Diff Review</h2>
              <div className="row">
                <input
                  type="number"
                  min="1"
                  value={prNumber}
                  onChange={(e) => setPrNumber(e.target.value)}
                  style={{ width: 110 }}
                  placeholder="PR #"
                />
                <input
                  style={{ flex: 1 }}
                  value={prFocus}
                  onChange={(e) => setPrFocus(e.target.value)}
                  placeholder="Optional focus (e.g., concurrency, null safety)"
                />
                <button
                  className="btn"
                  disabled={loading || !prNumber}
                  onClick={() =>
                    runAction(async () =>
                      setPrResult(
                        await api.reviewPr(
                          owner,
                          repo,
                          Number(prNumber),
                          { focus: prFocus || null, maxFiles: 15 },
                          apiKey
                        )
                      )
                    )
                  }
                >
                  Review PR
                </button>
              </div>
              {prResult && (
                <div style={{ marginTop: 16 }}>
                  <div className="row" style={{ justifyContent: 'space-between', marginBottom: 6 }}>
                    <span className="muted">
                      PR #{prResult.pullNumber}: {prResult.title} ({prResult.filesReviewed} files)
                    </span>
                    <button
                      className="btn btn-secondary"
                      onClick={() =>
                        downloadMarkdown(
                          `${repo}-pr-${prResult.pullNumber}-review.md`,
                          `# PR #${prResult.pullNumber}: ${prResult.title}\n\n${prResult.review || ''}`
                        )
                      }
                    >
                      Export .md
                    </button>
                  </div>
                  <div className="markdown">
                    <ReactMarkdown>{prResult.review || ''}</ReactMarkdown>
                  </div>
                </div>
              )}
            </section>
          )}

          {tab === 'compare' && (
            <section className="card">
              <h2>Compare Branches, Tags, or Commits</h2>
              <div className="row">
                <input
                  value={compareBase}
                  onChange={(e) => setCompareBase(e.target.value)}
                  placeholder="Base ref (e.g., v1.0.0)"
                />
                <span className="muted">...</span>
                <input
                  value={compareHead}
                  onChange={(e) => setCompareHead(e.target.value)}
                  placeholder="Head ref (e.g., main)"
                />
                <button
                  className="btn"
                  disabled={loading || !compareBase.trim() || !compareHead.trim()}
                  onClick={() =>
                    runAction(async () =>
                      setCompareResult(
                        await api.compareRefs(
                          owner,
                          repo,
                          { base: compareBase.trim(), head: compareHead.trim(), maxFiles: 15 },
                          apiKey
                        )
                      )
                    )
                  }
                >
                  Compare & Summarize
                </button>
              </div>
              {compareResult && (
                <div style={{ marginTop: 16 }}>
                  <div className="row" style={{ justifyContent: 'space-between', marginBottom: 6 }}>
                    <span className="muted">
                      {compareResult.base}...{compareResult.head} ({compareResult.status},{' '}
                      {compareResult.totalCommits} commits)
                    </span>
                    <button
                      className="btn btn-secondary"
                      onClick={() =>
                        downloadMarkdown(
                          `${repo}-compare-${compareResult.base}-${compareResult.head}.md`,
                          `# ${compareResult.repository}: ${compareResult.base}...${compareResult.head}\n\n${compareResult.summary || ''}`
                        )
                      }
                    >
                      Export .md
                    </button>
                  </div>
                  <div className="markdown">
                    <ReactMarkdown>{compareResult.summary || ''}</ReactMarkdown>
                  </div>
                </div>
              )}
            </section>
          )}

          {tab === 'jobs' && (
            <section className="card">
              <div className="row" style={{ justifyContent: 'space-between', marginBottom: 12 }}>
                <h2 style={{ margin: 0 }}>Asynchronous Indexing Jobs</h2>
                <button className="btn btn-secondary" onClick={loadJobs} disabled={loading}>
                  Refresh
                </button>
              </div>
              {jobs.length === 0 ? (
                <p className="muted">No indexing jobs yet.</p>
              ) : (
                <table>
                  <thead>
                    <tr>
                      <th>Job ID</th>
                      <th>Repository</th>
                      <th>Status</th>
                      <th>Chunks</th>
                    </tr>
                  </thead>
                  <tbody>
                    {jobs.map((job) => (
                      <tr key={job.jobId}>
                        <td className="muted">{job.jobId.slice(0, 8)}...</td>
                        <td>{job.repository}</td>
                        <td>
                          <span className={`pill ${job.status}`}>{job.status}</span>
                        </td>
                        <td>{job.result?.chunksStored ?? job.errorMessage ?? '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </section>
          )}

          {tab === 'history' && (
            <section className="card">
              <div className="row" style={{ justifyContent: 'space-between', marginBottom: 12 }}>
                <h2 style={{ margin: 0 }}>Saved Analysis History</h2>
                <button className="btn btn-secondary" onClick={loadHistory} disabled={loading}>
                  Refresh
                </button>
              </div>
              {history.length === 0 ? (
                <p className="muted">No saved analyses yet.</p>
              ) : (
                history.map((entry) => (
                  <details key={entry.id} className="citation">
                    <summary>
                      [{entry.kind}] {entry.repository} {entry.target ? `(${entry.target})` : ''} —{' '}
                      {entry.promptSummary}
                    </summary>
                    <div className="row" style={{ justifyContent: 'space-between', margin: '8px 0' }}>
                      <span className="muted">Model: {entry.model}</span>
                      <button
                        className="btn btn-danger"
                        onClick={() =>
                          runAction(async () => {
                            await api.deleteHistory(entry.id, apiKey);
                            setHistory(await api.listHistory('', apiKey));
                          })
                        }
                      >
                        Delete
                      </button>
                    </div>
                    <div className="markdown">
                      <ReactMarkdown>{entry.output || ''}</ReactMarkdown>
                    </div>
                  </details>
                ))
              )}
            </section>
          )}
        </main>
      </div>
    </div>
  );
}
