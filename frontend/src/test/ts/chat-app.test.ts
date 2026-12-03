import * as fs from 'fs';
import * as path from 'path';
import { ApiKeySettings, API_KEY_STORAGE_NAME } from '../../main/ts/api-key-settings';
import { ChatApp } from '../../main/ts/chat-app';
import { FetchFn } from '../../main/ts/api';
import { MessageDto } from '../../main/ts/types';

const INDEX_HTML = path.resolve(__dirname, '../../main/resources/META-INF/resources/index.html');
const GREETING = "Hi, I'm AIgeny. How can I help?";
const ERROR_NOTICE = 'Something went wrong. Please try again.';

function el<T extends HTMLElement>(id: string): T {
  return document.getElementById(id) as T;
}

function tagline(): string {
  return el('sidebar-tagline').textContent ?? '';
}

function type(text: string): void {
  const input = el<HTMLTextAreaElement>('user-input');
  input.value = text;
  input.dispatchEvent(new Event('input'));
}

function texts(): string[] {
  return Array.from(document.querySelectorAll('[data-testid="message"] .message__bubble')).map(
    (e) => e.textContent ?? '',
  );
}

function res(status: number, body: unknown): Response {
  return { ok: status >= 200 && status < 300, status, json: async () => body } as Response;
}

function echoReply(body: string): Response {
  const message: MessageDto = {
    sender: 'AIGENY',
    timestamp: '2026-11-29T14:00:31Z',
    parts: [{ type: 'TEXT', text: body }],
  };
  return res(200, { message });
}

const echoFetch: FetchFn = async (_url, init) => {
  const messages = JSON.parse(init!.body as string).messages as MessageDto[];
  return echoReply(messages[messages.length - 1].parts[0].text);
};

const KEY = 'sk-ant-test';
const REJECTED = 'Your API key was rejected. Please check it in the settings.';
const KEY_HINT = 'Enter your Anthropic API key in the settings to start chatting.';

class MemoryStorage {
  readonly data = new Map<string, string>();
  getItem(key: string): string | null {
    return this.data.get(key) ?? null;
  }
  setItem(key: string, value: string): void {
    this.data.set(key, value);
  }
  removeItem(key: string): void {
    this.data.delete(key);
  }
}

let storage: MemoryStorage;

function newApp(fetchFn: FetchFn, key: string | null = KEY): ChatApp {
  storage = new MemoryStorage();
  if (key !== null) {
    storage.setItem(API_KEY_STORAGE_NAME, key);
  }
  const settings = new ApiKeySettings(document, () => storage as unknown as Storage);
  return new ChatApp(document, fetchFn, settings);
}

async function flush(): Promise<void> {
  await new Promise((resolve) => setTimeout(resolve, 0));
}

async function sendMessage(text: string): Promise<void> {
  type(text);
  el('send-button').click();
  await flush();
}

beforeEach(() => {
  const html = fs.readFileSync(INDEX_HTML, 'utf8');
  document.body.innerHTML = new DOMParser().parseFromString(html, 'text/html').body.innerHTML;
});

describe('initial state', () => {
  it('shows only the greeting as an AIgeny message and a disabled send button', () => {
    newApp(echoFetch);

    expect(texts()).toEqual([GREETING]);
    expect(document.querySelector('[data-testid="message"]')!.getAttribute('data-sender')).toBe('AIGENY');
    expect(el<HTMLButtonElement>('send-button').disabled).toBe(true);
    expect(el('pending-indicator').hidden).toBe(true);
    expect(tagline()).toBe('Ready, Comrade.');
  });

  it('limits the input to 4096 characters', () => {
    newApp(echoFetch);

    expect(el<HTMLTextAreaElement>('user-input').maxLength).toBe(4096);
    type('x'.repeat(5000));
    expect(el<HTMLTextAreaElement>('user-input').value).toHaveLength(4096);
  });
});

describe('send button state', () => {
  it('is enabled for text and disabled for empty or whitespace-only input', () => {
    newApp(echoFetch);
    const button = el<HTMLButtonElement>('send-button');

    type('Hi');
    expect(button.disabled).toBe(false);
    type('   \n ');
    expect(button.disabled).toBe(true);
    type('');
    expect(button.disabled).toBe(true);
  });

  it('does nothing when clicked while disabled input is whitespace', async () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn);

    type('   ');
    el('send-button').click();
    await flush();

    expect(fetchFn).not.toHaveBeenCalled();
    expect(texts()).toEqual([GREETING]);
  });

  it('is the next focusable element after the input', () => {
    newApp(echoFetch);
    const input = el<HTMLTextAreaElement>('user-input');

    const focusable = Array.from(document.querySelectorAll('textarea, button'));
    expect(focusable.indexOf(el('send-button'))).toBe(focusable.indexOf(input) + 1);
  });
});

describe('Enter key', () => {
  function pressEnter(init: KeyboardEventInit = {}, keyCode = 13): KeyboardEvent {
    const event = new KeyboardEvent('keydown', { key: 'Enter', bubbles: true, cancelable: true, ...init });
    Object.defineProperty(event, 'keyCode', { value: keyCode });
    el('user-input').dispatchEvent(event);
    return event;
  }

  it('sends the message like the send button and inserts no new line', async () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn);

    type('Hello AIgeny');
    const event = pressEnter();
    await flush();

    expect(event.defaultPrevented).toBe(true);
    expect(texts()).toEqual([GREETING, 'Hello AIgeny', 'Hello AIgeny']);
    expect(el<HTMLTextAreaElement>('user-input').value).toBe('');
    expect(JSON.parse(fetchFn.mock.calls[0][1]!.body as string).messages).toHaveLength(1);
  });

  it('does not send with Shift and keeps the default new line', async () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn);

    type('line one');
    const event = pressEnter({ shiftKey: true });
    await flush();

    expect(event.defaultPrevented).toBe(false);
    expect(fetchFn).not.toHaveBeenCalled();
    expect(texts()).toEqual([GREETING]);
  });

  it('does nothing for an empty or whitespace-only input and inserts no new line', async () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn);

    expect(pressEnter().defaultPrevented).toBe(true);
    type('   ');
    expect(pressEnter().defaultPrevented).toBe(true);
    await flush();

    expect(fetchFn).not.toHaveBeenCalled();
    expect(texts()).toEqual([GREETING]);
  });

  it('does not send without a saved key', async () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn, null);

    type('Hi');
    pressEnter();
    await flush();

    expect(fetchFn).not.toHaveBeenCalled();
  });

  it('does not send while a reply is pending', async () => {
    let resolveFetch!: (response: Response) => void;
    const fetchFn = jest.fn<ReturnType<FetchFn>, Parameters<FetchFn>>(
      () => new Promise<Response>((resolve) => (resolveFetch = resolve)),
    );
    newApp(fetchFn);

    type('first');
    pressEnter();
    type('second');
    pressEnter();
    await flush();

    expect(fetchFn).toHaveBeenCalledTimes(1);
    resolveFetch(echoReply('first'));
    await flush();
  });

  it('does not send while an IME composition is active', async () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn);

    type('こんにちは');
    const composing = pressEnter({ isComposing: true });
    const legacy = pressEnter({}, 229);
    await flush();

    expect(composing.defaultPrevented).toBe(false);
    expect(legacy.defaultPrevented).toBe(false);
    expect(fetchFn).not.toHaveBeenCalled();
  });
});

describe('sending', () => {
  it('shows the user message and the echo, clears the input, refocuses it', async () => {
    newApp(echoFetch);

    await sendMessage('Hello AIgeny');

    expect(texts()).toEqual([GREETING, 'Hello AIgeny', 'Hello AIgeny']);
    const senders = Array.from(document.querySelectorAll('[data-testid="message"]')).map((e) =>
      e.getAttribute('data-sender'),
    );
    expect(senders).toEqual(['AIGENY', 'USER', 'AIGENY']);
    expect(el<HTMLTextAreaElement>('user-input').value).toBe('');
    expect(document.activeElement).toBe(el('user-input'));
    expect(el<HTMLButtonElement>('send-button').disabled).toBe(true);
  });

  it('keeps line breaks (text content with newlines, pre-wrap styling)', async () => {
    newApp(echoFetch);

    await sendMessage('line one\nline two');

    expect(texts().slice(1)).toEqual(['line one\nline two', 'line one\nline two']);
  });

  it('keeps messages in order and sends the full conversation without the greeting', async () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn);

    await sendMessage('first');
    await sendMessage('second');

    expect(texts()).toEqual([GREETING, 'first', 'first', 'second', 'second']);
    const sent = JSON.parse(fetchFn.mock.calls[1][1]!.body as string).messages as MessageDto[];
    expect(sent.map((m) => [m.sender, m.parts[0].text])).toEqual([
      ['USER', 'first'],
      ['AIGENY', 'first'],
      ['USER', 'second'],
    ]);
  });
});

describe('pending state', () => {
  it('disables input and button and shows the indicator until the reply arrives', async () => {
    let resolve!: (r: Response) => void;
    const fetchFn: FetchFn = () => new Promise<Response>((r) => (resolve = r));
    newApp(fetchFn);

    await sendMessage('Hello AIgeny');

    expect(el('pending-indicator').hidden).toBe(false);
    expect(el<HTMLTextAreaElement>('user-input').disabled).toBe(true);
    expect(el<HTMLButtonElement>('send-button').disabled).toBe(true);
    expect(tagline()).toBe('AIgeny is thinking...');

    resolve(echoReply('Hello AIgeny'));
    await flush();

    expect(tagline()).toBe('Ready, Comrade.');
    expect(el('pending-indicator').hidden).toBe(true);
    expect(el<HTMLTextAreaElement>('user-input').disabled).toBe(false);
    expect(document.activeElement).toBe(el('user-input'));
    expect(el<HTMLButtonElement>('send-button').disabled).toBe(true);
  });
});

describe('error handling', () => {
  const failures: [string, FetchFn][] = [
    ['network error', () => Promise.reject(new TypeError('Failed to fetch'))],
    ['HTTP 400', async () => res(400, { error: { code: 'INVALID_REQUEST', message: 'secret' } })],
    ['HTTP 500', async () => res(500, { error: { code: 'INTERNAL_ERROR', message: 'secret' } })],
    ['HTTP 502', async () => res(502, { error: { code: 'UPSTREAM_ERROR', message: 'secret' } })],
  ];

  it.each(failures)('shows the fixed notice on %s and re-enables the input', async (_name, fetchFn) => {
    newApp(fetchFn);

    await sendMessage('Hello AIgeny');

    expect(texts()).toEqual([GREETING, 'Hello AIgeny']);
    const notice = document.querySelector('[data-testid="error-notice"]')!;
    expect(notice.textContent).toBe(ERROR_NOTICE);
    expect(document.body.textContent).not.toContain('secret');
    expect(el('pending-indicator').hidden).toBe(true);
    expect(tagline()).toBe('Ready, Comrade.');
    expect(el<HTMLTextAreaElement>('user-input').disabled).toBe(false);
    expect(document.activeElement).toBe(el('user-input'));
  });

  it('keeps the conversation, can continue, and the notice is not sent to the backend', async () => {
    let failing = false;
    const fetchFn = jest.fn<Promise<Response>, Parameters<FetchFn>>(async (url, init) =>
      failing ? res(500, {}) : echoFetch(url, init),
    );
    newApp(fetchFn);

    await sendMessage('before');
    failing = true;
    await sendMessage('will fail');
    expect(document.querySelectorAll('[data-testid="error-notice"]')).toHaveLength(1);
    expect(texts()).toEqual([GREETING, 'before', 'before', 'will fail']);

    failing = false;
    await sendMessage('will work');

    expect(texts()).toEqual([GREETING, 'before', 'before', 'will fail', 'will work', 'will work']);
    expect(document.querySelectorAll('[data-testid="error-notice"]')).toHaveLength(0);
    const sent = JSON.parse(fetchFn.mock.calls[2][1]!.body as string).messages as MessageDto[];
    expect(sent.map((m) => m.parts[0].text)).toEqual(['before', 'before', 'will fail', 'will work']);
  });
});

describe('clear chat', () => {
  const clearButton = () => el<HTMLButtonElement>('clear-button');

  it('is disabled initially and does not call the backend', () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn);

    expect(clearButton().disabled).toBe(true);
    type('draft only');
    expect(clearButton().disabled).toBe(true);
    clearButton().click();
    expect(fetchFn).not.toHaveBeenCalled();
  });

  it('is the focusable element after the send button', () => {
    newApp(echoFetch);

    const focusable = Array.from(document.querySelectorAll('textarea, button'));
    expect(focusable.indexOf(clearButton())).toBe(focusable.indexOf(el('send-button')) + 1);
  });

  it('resets to the greeting after replies, clears the input and focuses it, without a backend call', async () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn);
    await sendMessage('Hello AIgeny');
    expect(clearButton().disabled).toBe(false);
    type('draft');

    clearButton().click();

    expect(texts()).toEqual([GREETING]);
    expect(el<HTMLTextAreaElement>('user-input').value).toBe('');
    expect(el<HTMLButtonElement>('send-button').disabled).toBe(true);
    expect(clearButton().disabled).toBe(true);
    expect(document.activeElement).toBe(el('user-input'));
    expect(fetchFn).toHaveBeenCalledTimes(1);
  });

  it('removes the error notice and starts a new conversation', async () => {
    let failing = true;
    const fetchFn = jest.fn<Promise<Response>, Parameters<FetchFn>>(async (url, init) =>
      failing ? res(500, {}) : echoFetch(url, init),
    );
    newApp(fetchFn);
    await sendMessage('will fail');
    expect(clearButton().disabled).toBe(false);

    clearButton().click();

    expect(document.querySelectorAll('[data-testid="error-notice"]')).toHaveLength(0);
    expect(texts()).toEqual([GREETING]);

    failing = false;
    await sendMessage('fresh');
    const sent = JSON.parse(fetchFn.mock.calls[1][1]!.body as string).messages as MessageDto[];
    expect(sent.map((m) => m.parts[0].text)).toEqual(['fresh']);
  });

  it('is disabled while a reply is pending', async () => {
    let resolve!: (r: Response) => void;
    const fetchFn: FetchFn = () => new Promise<Response>((r) => (resolve = r));
    newApp(fetchFn);

    await sendMessage('Hello AIgeny');
    expect(clearButton().disabled).toBe(true);
    clearButton().click();
    expect(texts()).toEqual([GREETING, 'Hello AIgeny']);

    resolve(echoReply('Hello AIgeny'));
    await flush();
    expect(clearButton().disabled).toBe(false);
  });
});

describe('API key', () => {
  it('without a key the input and send button are disabled and the hint is shown', () => {
    newApp(echoFetch, null);

    expect(el<HTMLTextAreaElement>('user-input').disabled).toBe(true);
    expect(el<HTMLButtonElement>('send-button').disabled).toBe(true);
    expect(el('key-hint').hidden).toBe(false);
    expect(el('key-hint').textContent).toBe(KEY_HINT);
    expect(texts()).toEqual([GREETING]);
  });

  it('with a key the hint is hidden and the input is enabled', () => {
    newApp(echoFetch);

    expect(el('key-hint').hidden).toBe(true);
    expect(el<HTMLTextAreaElement>('user-input').disabled).toBe(false);
  });

  it('saving a key enables the chat and focuses the input, removing it disables the chat again', () => {
    newApp(echoFetch, null);
    el('token-button').click();
    const keyInput = el<HTMLInputElement>('key-input');
    keyInput.value = 'sk-ant-1';
    keyInput.dispatchEvent(new Event('input'));
    el<HTMLButtonElement>('key-save-button').click();

    expect(el('key-hint').hidden).toBe(true);
    expect(el<HTMLTextAreaElement>('user-input').disabled).toBe(false);
    expect(document.activeElement).toBe(el('user-input'));

    el('token-button').click();
    el('key-remove-button').click();

    expect(el('key-hint').hidden).toBe(false);
    expect(el<HTMLTextAreaElement>('user-input').disabled).toBe(true);
    expect(el<HTMLButtonElement>('send-button').disabled).toBe(true);
  });

  it('sends the saved key in the X-Anthropic-Api-Key header, never in the body', async () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn);

    await sendMessage('Hello');

    const init = fetchFn.mock.calls[0][1]!;
    expect((init.headers as Record<string, string>)['X-Anthropic-Api-Key']).toBe(KEY);
    expect(init.body as string).not.toContain(KEY);
  });

  it('uses a key replaced between requests', async () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn);
    await sendMessage('one');
    storage.setItem(API_KEY_STORAGE_NAME, 'sk-ant-other');
    await sendMessage('two');

    expect((fetchFn.mock.calls[1][1]!.headers as Record<string, string>)['X-Anthropic-Api-Key']).toBe('sk-ant-other');
  });

  it('shows the rejected-key notice on HTTP 401 and keeps the key and the conversation', async () => {
    newApp(async () => res(401, { error: { code: 'UNAUTHORIZED', message: 'secret' } }));

    await sendMessage('Hello');

    expect(document.querySelector('[data-testid=\"error-notice\"]')!.textContent).toBe(REJECTED);
    expect(document.body.textContent).not.toContain('secret');
    expect(texts()).toEqual([GREETING, 'Hello']);
    expect(storage.getItem(API_KEY_STORAGE_NAME)).toBe(KEY);
    expect(el<HTMLTextAreaElement>('user-input').disabled).toBe(false);
  });

  it('the generic notice stays for other failures', async () => {
    newApp(async () => res(500, {}));

    await sendMessage('Hello');

    expect(document.querySelector('[data-testid=\"error-notice\"]')!.textContent).toBe(ERROR_NOTICE);
  });

  it('does not send without a key', async () => {
    const fetchFn = jest.fn(echoFetch);
    newApp(fetchFn, null);

    type('Hello');
    el('send-button').click();
    await flush();

    expect(fetchFn).not.toHaveBeenCalled();
  });

  it('disables the token button while a reply is pending', async () => {
    let resolve!: (r: Response) => void;
    newApp(() => new Promise<Response>((r) => (resolve = r)));

    await sendMessage('Hello');
    expect(el<HTMLButtonElement>('token-button').disabled).toBe(true);

    resolve(echoReply('Hi'));
    await flush();
    expect(el<HTMLButtonElement>('token-button').disabled).toBe(false);
  });

  it('clear chat works without a key', async () => {
    newApp(echoFetch);
    await sendMessage('Hello');
    storage.removeItem(API_KEY_STORAGE_NAME);
    el('token-button').click();

    el<HTMLButtonElement>('clear-button').click();

    expect(texts()).toEqual([GREETING]);
  });

  it('renders HTML in a reply as plain text', async () => {
    newApp(async () => echoReply('<img src=x onerror=alert(1)><b>bold</b>'));

    await sendMessage('Hello');

    expect(document.querySelector('.message--aigeny:last-of-type img')).toBeNull();
    expect(texts()[2]).toBe('<img src=x onerror=alert(1)><b>bold</b>');
  });
});
