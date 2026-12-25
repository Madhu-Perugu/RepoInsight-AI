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
  });
});
