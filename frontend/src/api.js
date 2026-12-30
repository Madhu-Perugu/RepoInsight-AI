const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api/v1';

async function request(path, { method = 'GET', body, apiKey } = {}) {
  const headers = {};
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (apiKey && apiKey.trim()) {
    headers['X-API-Key'] = apiKey.trim();
  }

  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined
  });

  if (res.status === 204) {
    return null;
  }

  const text = await res.text();
  const data = text ? JSON.parse(text) : null;

  if (!res.ok) {
    const message = data?.detail || data?.title || `Request failed (${res.status})`;
    throw new Error(message);
  }
  return data;
}

export const api = {
  health: () => request('/health'),
  getRepositoryTree: (owner, repo, branch, apiKey) => {
    const query = branch && branch.trim() ? `?branch=${encodeURIComponent(branch.trim())}` : '';
    return request(`/repositories/${owner}/${repo}${query}`, { apiKey });
  },
  getFileContent: (owner, repo, path, ref, apiKey) => {
    const params = new URLSearchParams({ path });
    if (ref && ref.trim()) {
      params.set('ref', ref.trim());
    }
    return request(`/repositories/${owner}/${repo}/files?${params.toString()}`, { apiKey });
  },
  listRepositories: (apiKey) => request('/repositories', { apiKey }),
  deleteRepository: (owner, repo, apiKey) =>
    request(`/repositories/${owner}/${repo}`, { method: 'DELETE', apiKey }),
  indexRepositoryAsync: (owner, repo, payload, apiKey) =>
    request(`/repositories/${owner}/${repo}/index/async`, { method: 'POST', body: payload, apiKey }),
  listJobs: (apiKey) => request('/index-jobs', { apiKey }),
  search: (owner, repo, query, topK, apiKey) =>
    request(`/repositories/${owner}/${repo}/search?query=${encodeURIComponent(query)}&topK=${topK}`, { apiKey }),
  ask: (owner, repo, payload, apiKey) =>
    request(`/repositories/${owner}/${repo}/ask`, { method: 'POST', body: payload, apiKey }),
  askStream: async (owner, repo, payload, apiKey, { onReferences, onToken, onDone } = {}) => {
    const headers = { 'Content-Type': 'application/json' };
    if (apiKey && apiKey.trim()) {
      headers['X-API-Key'] = apiKey.trim();
    }
    const res = await fetch(`${API_BASE}/repositories/${owner}/${repo}/ask/stream`, {
      method: 'POST',
      headers,
      body: JSON.stringify(payload)
    });
    if (!res.ok) {
      throw new Error(`Streaming request failed (${res.status})`);
    }
    const reader = res.body.getReader();
    const decoder = new TextDecoder();
    let buffer = '';
    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      const frames = buffer.split('\n\n');
      buffer = frames.pop() || '';
      for (const frame of frames) {
        let eventName = 'message';
        const dataLines = [];
        for (const line of frame.split('\n')) {
          if (line.startsWith('event:')) eventName = line.slice(6).trim();
          else if (line.startsWith('data:')) dataLines.push(line.slice(5).trimStart());
        }
        const data = dataLines.join('\n');
        if (eventName === 'references' && onReferences && data) {
          onReferences(JSON.parse(data));
        } else if (eventName === 'token' && onToken) {
          onToken(data);
        } else if (eventName === 'done' && onDone) {
          onDone();
        }
      }
    }
  },
  analyzeFile: (owner, repo, payload, apiKey) =>
    request(`/repositories/${owner}/${repo}/analyze`, { method: 'POST', body: payload, apiKey }),
  audit: (owner, repo, payload, apiKey) =>
    request(`/repositories/${owner}/${repo}/audit`, { method: 'POST', body: payload, apiKey }),
  reviewPr: (owner, repo, pullNumber, payload, apiKey) =>
    request(`/repositories/${owner}/${repo}/pulls/${pullNumber}/review`, { method: 'POST', body: payload, apiKey }),
  compareRefs: (owner, repo, payload, apiKey) =>
    request(`/repositories/${owner}/${repo}/compare`, { method: 'POST', body: payload, apiKey }),
  listHistory: (repository, apiKey) => {
    const query = repository && repository.trim() ? `?repository=${encodeURIComponent(repository.trim())}` : '';
    return request(`/history${query}`, { apiKey });
  },
  deleteHistory: (id, apiKey) => request(`/history/${id}`, { method: 'DELETE', apiKey })
};
