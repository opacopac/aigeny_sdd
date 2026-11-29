import { ChatRequest, ChatResponse, MessageDto } from './types.js';

export type FetchFn = (input: string, init?: RequestInit) => Promise<Response>;

export const API_KEY_HEADER = 'X-Anthropic-Api-Key';

export class HttpError extends Error {
  constructor(readonly status: number) {
    super(`Chat request failed with HTTP ${status}`);
  }
}

/** Sends the full conversation with the API key and returns the reply. Rejects on network errors, non-2xx (HttpError) and malformed responses. */
export async function sendChat(messages: readonly MessageDto[], apiKey: string, fetchFn: FetchFn): Promise<MessageDto> {
  const request: ChatRequest = { messages: [...messages] };
  const response = await fetchFn('/api/chat', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', [API_KEY_HEADER]: apiKey },
    body: JSON.stringify(request),
  });
  if (!response.ok) {
    throw new HttpError(response.status);
  }
  const body = (await response.json()) as Partial<ChatResponse>;
  if (!body.message || !Array.isArray(body.message.parts)) {
    throw new Error('Malformed chat response');
  }
  return body.message;
}
