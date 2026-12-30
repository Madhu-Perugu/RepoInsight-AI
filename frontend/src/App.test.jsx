import '@testing-library/jest-dom/vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from './App.jsx';

describe('App dashboard', () => {
  beforeEach(() => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation((url) => {
        if (url.endsWith('/health')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () => JSON.stringify({ status: 'UP' })
          });
        }
        if (url.endsWith('/repositories')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () =>
              JSON.stringify([
                {
                  fullName: 'octocat/Hello-World',
                  defaultBranch: 'main',
                  language: 'Java',
                  chunkCount: 4
                }
              ])
          });
        }
        return Promise.resolve({
          ok: true,
          status: 200,
          text: async () => JSON.stringify([])
        });
      })
    );
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it('renders backend health status and indexed repositories', async () => {
    render(<App />);

    await waitFor(() => {
      expect(screen.getByText('Backend: UP')).toBeInTheDocument();
    });
    expect(screen.getByText('octocat/Hello-World')).toBeInTheDocument();
  });

  it('switches to RAG Q&A tab and renders Markdown answer', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation((url) => {
        if (url.endsWith('/health')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () => JSON.stringify({ status: 'UP' })
          });
        }
        if (url.endsWith('/ask')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () =>
              JSON.stringify({
                model: 'gemini-2.5-flash',
                answer: '## Overview\n\nUses **Spring Boot**.',
                references: [
                  {
                    filePath: 'pom.xml',
                    chunkIndex: 0,
                    similarity: 0.912,
                    content: '<artifactId>spring-boot-starter-webmvc</artifactId>'
                  }
                ]
              })
          });
        }
        return Promise.resolve({
          ok: true,
          status: 200,
          text: async () => JSON.stringify([])
        });
      })
    );

    render(<App />);
    fireEvent.click(screen.getByText('RAG Q&A'));
    fireEvent.change(screen.getByPlaceholderText(/Ask an architecture/i), {
      target: { value: 'What framework?' }
    });
    await waitFor(() => {
      expect(screen.getByText('Ask RepoInsight AI')).not.toBeDisabled();
    });
    fireEvent.click(screen.getByText('Ask RepoInsight AI'));

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Overview' })).toBeInTheDocument();
    });
    expect(screen.getByText('Spring Boot')).toBeInTheDocument();
    expect(screen.getByText(/pom\.xml \(chunk 0\)/i)).toBeInTheDocument();
  });

  it('switches to File Analysis tab and renders analysis', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation((url) => {
        if (url.endsWith('/health')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () => JSON.stringify({ status: 'UP' })
          });
        }
        if (url.endsWith('/analyze')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () =>
              JSON.stringify({
                path: 'src/Main.java',
                model: 'gemini-2.5-flash',
                analysis: '### Findings\n\nNo issues found.'
              })
          });
        }
        return Promise.resolve({
          ok: true,
          status: 200,
          text: async () => JSON.stringify([])
        });
      })
    );

    render(<App />);
    fireEvent.click(screen.getByText('File Analysis'));
    fireEvent.change(screen.getByPlaceholderText(/File path/i), {
      target: { value: 'src/Main.java' }
    });
    await waitFor(() => {
      expect(screen.getByText('Analyze File')).not.toBeDisabled();
    });
    fireEvent.click(screen.getByText('Analyze File'));

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Findings' })).toBeInTheDocument();
    });
    expect(screen.getByText('No issues found.')).toBeInTheDocument();
    expect(screen.getByText('Export .md')).toBeInTheDocument();
  });

  it('browses repository tree, previews file, and jumps to File Analysis', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation((url) => {
        if (url.endsWith('/health')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () => JSON.stringify({ status: 'UP' })
          });
        }
        if (url.includes('/repositories/octocat/Hello-World/files')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () =>
              JSON.stringify({
                path: 'src/App.java',
                content: 'public class App {}'
              })
          });
        }
        if (url.endsWith('/repositories/octocat/Hello-World')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () =>
              JSON.stringify({
                fullName: 'octocat/Hello-World',
                branch: 'main',
                language: 'Java',
                stars: 42,
                fileCount: 2,
                files: ['README.md', 'src/App.java']
              })
          });
        }
        return Promise.resolve({
          ok: true,
          status: 200,
          text: async () => JSON.stringify([])
        });
      })
    );

    render(<App />);
    fireEvent.click(screen.getByText('File Browser'));
    await waitFor(() => {
      expect(screen.getByText('Load File Tree')).not.toBeDisabled();
    });
    fireEvent.click(screen.getByText('Load File Tree'));

    await waitFor(() => {
      expect(screen.getByText('src/App.java')).toBeInTheDocument();
    });
    fireEvent.click(screen.getByText('src/App.java'));

    await waitFor(() => {
      expect(screen.getByText('public class App {}')).toBeInTheDocument();
    });
    fireEvent.click(screen.getByText('Analyze with AI →'));

    expect(screen.getByText('Single-File AI Analysis')).toBeInTheDocument();
    expect(screen.getByDisplayValue('src/App.java')).toBeInTheDocument();
  });

  it('loads saved history entries in History tab', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation((url) => {
        if (url.endsWith('/health')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () => JSON.stringify({ status: 'UP' })
          });
        }
        if (url.endsWith('/history')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () =>
              JSON.stringify([
                {
                  id: 1,
                  kind: 'AUDIT',
                  repository: 'octocat/Hello-World',
                  target: 'FULL',
                  model: 'gemini-2.5-flash',
                  promptSummary: 'Full audit',
                  output: 'All good.'
                }
              ])
          });
        }
        return Promise.resolve({
          ok: true,
          status: 200,
          text: async () => JSON.stringify([])
        });
      })
    );

    render(<App />);
    fireEvent.click(screen.getByText('History'));

    await waitFor(() => {
      expect(screen.getByText(/\[AUDIT\] octocat\/Hello-World/i)).toBeInTheDocument();
    });
  });

  it('compares two refs in Compare Refs tab', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockImplementation((url) => {
        if (url.endsWith('/health')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () => JSON.stringify({ status: 'UP' })
          });
        }
        if (url.endsWith('/compare')) {
          return Promise.resolve({
            ok: true,
            status: 200,
            text: async () =>
              JSON.stringify({
                repository: 'octocat/Hello-World',
                base: 'v1.0.0',
                head: 'main',
                status: 'ahead',
                totalCommits: 3,
                summary: '### Changelog\n\nAdded compare endpoint.'
              })
          });
        }
        return Promise.resolve({
          ok: true,
          status: 200,
          text: async () => JSON.stringify([])
        });
      })
    );

    render(<App />);
    fireEvent.click(screen.getByText('Compare Refs'));
    await waitFor(() => {
      expect(screen.getByText('Compare & Summarize')).not.toBeDisabled();
    });
    fireEvent.click(screen.getByText('Compare & Summarize'));

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: 'Changelog' })).toBeInTheDocument();
    });
    expect(screen.getByText('Added compare endpoint.')).toBeInTheDocument();
  });
});
