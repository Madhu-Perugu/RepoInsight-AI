import { afterEach, describe, expect, it, vi } from 'vitest';
import { api } from './api.js';

describe('api client', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('sends X-API-Key header when provided', async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      text: async () => JSON.stringify([])
    });
    vi.stubGlobal('fetch', fetchMock);

    await api.listRepositories('my-secret-key');

    expect(fetchMock).toHaveBeenCalledWith(
      '/api/v1/repositories',
      expect.objectContaining({
        method: 'GET',
        headers: { 'X-API-Key': 'my-secret-key' }
      })
    );
  });

  it('throws ProblemDetail message on error response', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: false,
        status: 404,
        text: async () => JSON.stringify({ title: 'Repository Not Indexed', detail: 'Not indexed yet' })
      })
    );

    await expect(api.listRepositories()).rejects.toThrow('Not indexed yet');
  });

  it('returns null on 204 No Content', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        status: 204,
        text: async () => ''
      })
    );

    await expect(api.deleteRepository('octocat', 'Hello-World')).resolves.toBeNull();
  });

  it('parses SSE events in askStream', async () => {
    const encoder = new TextEncoder();
    const stream = new ReadableStream({
      start(controller) {
        controller.enqueue(
          encoder.encode(
            'event:references\ndata:[{"filePath":"App.java","chunkIndex":0,"similarity":0.9,"content":"class App {}"}]\n\n'
          )
        );
        controller.enqueue(encoder.encode('event:token\ndata:Hello \n\n'));
        controller.enqueue(encoder.encode('event:token\ndata:World\n\n'));
        controller.enqueue(encoder.encode('event:done\ndata:\n\n'));
        controller.close();
      }
    });

    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        status: 200,
        body: stream
      })
    );

    const refs = [];
    let text = '';
    let done = false;
    await api.askStream(
      'octocat',
      'Hello-World',
      { question: 'Hi' },
      '',
      {
        onReferences: (r) => refs.push(...r),
        onToken: (t) => {
          text += t;
        },
        onDone: () => {
          done = true;
        }
      }
    );

    expect(refs).toHaveLength(1);
    expect(text).toBe('Hello World');
    expect(done).toBe(true);
  });
});
