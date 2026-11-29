import { sendChat } from '../../main/ts/api';
import { MessageDto } from '../../main/ts/types';

const userMessage: MessageDto = { sender: 'USER', timestamp: 't', parts: [{ type: 'TEXT', text: 'hi' }] };
const reply: MessageDto = { sender: 'AIGENY', timestamp: 't2', parts: [{ type: 'TEXT', text: 'hi' }] };

function jsonResponse(status: number, body: unknown): Response {
  return { ok: status >= 200 && status < 300, status, json: async () => body } as Response;
}

describe('sendChat', () => {
  it('posts the full conversation and returns the reply', async () => {
    const fetchFn = jest.fn().mockResolvedValue(jsonResponse(200, { message: reply }));

    const result = await sendChat([userMessage], 'sk-ant-1', fetchFn);

    expect(result).toEqual(reply);
    const [url, init] = fetchFn.mock.calls[0];
    expect(url).toBe('/api/chat');
    expect(init.method).toBe('POST');
    expect(init.headers).toEqual({ 'Content-Type': 'application/json', 'X-Anthropic-Api-Key': 'sk-ant-1' });
    expect(JSON.parse(init.body)).toEqual({ messages: [userMessage] });
  });

  it.each([400, 401, 500, 502])('rejects on HTTP %i', async (status) => {
    const fetchFn = jest
      .fn()
      .mockResolvedValue(jsonResponse(status, { error: { code: 'INTERNAL_ERROR', message: 'x' } }));

    await expect(sendChat([userMessage], 'sk-ant-1', fetchFn)).rejects.toThrow(String(status));
  });

  it('rejects on network errors', async () => {
    const fetchFn = jest.fn().mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(sendChat([userMessage], 'sk-ant-1', fetchFn)).rejects.toThrow('Failed to fetch');
  });

  it('rejects on a malformed response', async () => {
    const fetchFn = jest.fn().mockResolvedValue(jsonResponse(200, { unexpected: true }));

    await expect(sendChat([userMessage], 'sk-ant-1', fetchFn)).rejects.toThrow('Malformed');
  });
});
