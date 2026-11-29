import * as fs from 'fs';
import * as path from 'path';
import { ApiKeySettings, API_KEY_STORAGE_NAME, STORAGE_ERROR_TEXT } from '../../main/ts/api-key-settings';

const INDEX_HTML = path.resolve(__dirname, '../../main/resources/META-INF/resources/index.html');

function el<T extends HTMLElement>(id: string): T {
  return document.getElementById(id) as T;
}

function typeKey(value: string): void {
  const input = el<HTMLInputElement>('key-input');
  input.value = value;
  input.dispatchEvent(new Event('input'));
}

function submit(): void {
  el('key-dialog').querySelector('form')!.dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }));
}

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

const asStorage = (s: unknown): (() => Storage) => () => s as Storage;

const blockedStorage = (): Storage => {
  throw new Error('blocked');
};

const fullStorage = {
  getItem: () => null,
  setItem: () => {
    throw new Error('quota');
  },
  removeItem: () => {
    throw new Error('blocked');
  },
};

function withKey(value = 'sk-ant-secret'): MemoryStorage {
  const storage = new MemoryStorage();
  storage.setItem(API_KEY_STORAGE_NAME, value);
  return storage;
}

beforeEach(() => {
  const html = fs.readFileSync(INDEX_HTML, 'utf8');
  document.body.innerHTML = new DOMParser().parseFromString(html, 'text/html').body.innerHTML;
});

describe('model row', () => {
  it('always shows the technical model id', () => {
    new ApiKeySettings(document, asStorage(new MemoryStorage()));
    expect(el('llm-model').textContent).toBe('claude-sonnet-5-5');

    document.body.innerHTML = document.body.innerHTML;
    new ApiKeySettings(document, asStorage(withKey()));
    expect(el('llm-model').textContent).toBe('claude-sonnet-5-5');
  });
});

describe('without a saved key', () => {
  it('shows "token missing" in red and "Set token", the dialog is closed', () => {
    new ApiKeySettings(document, asStorage(new MemoryStorage()));

    expect(el('llm-status').textContent).toBe('token missing');
    expect(el('llm-status').classList.contains('llm__status--missing')).toBe(true);
    expect(el('token-button').textContent).toBe('Set token');
    expect(el('key-dialog').hidden).toBe(true);
  });

  it('opens the dialog with an empty masked field, disabled Save and no Remove key', () => {
    new ApiKeySettings(document, asStorage(new MemoryStorage()));
    el('token-button').click();

    expect(el('key-dialog').hidden).toBe(false);
    expect(el<HTMLInputElement>('key-input').type).toBe('password');
    expect(el<HTMLInputElement>('key-input').value).toBe('');
    expect(el<HTMLButtonElement>('key-save-button').disabled).toBe(true);
    expect(el('key-remove-button').hidden).toBe(true);
    expect(document.activeElement).toBe(el('key-input'));
  });

  it('keeps Save disabled for a whitespace-only field and enables it otherwise', () => {
    new ApiKeySettings(document, asStorage(new MemoryStorage()));
    el('token-button').click();

    typeKey('   ');
    expect(el<HTMLButtonElement>('key-save-button').disabled).toBe(true);
    typeKey(' sk-ant-1 ');
    expect(el<HTMLButtonElement>('key-save-button').disabled).toBe(false);
  });

  it('Cancel closes the dialog, clears the field and stores nothing', () => {
    const storage = new MemoryStorage();
    const settings = new ApiKeySettings(document, asStorage(storage));
    el('token-button').click();
    typeKey('sk-ant-1');
    el('key-cancel-button').click();

    expect(el('key-dialog').hidden).toBe(true);
    expect(el<HTMLInputElement>('key-input').value).toBe('');
    expect(storage.data.size).toBe(0);
    expect(settings.key).toBeNull();
    expect(document.activeElement).toBe(el('token-button'));
  });

  it('Escape closes the dialog', () => {
    new ApiKeySettings(document, asStorage(new MemoryStorage()));
    el('token-button').click();
    el('key-input').dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));

    expect(el('key-dialog').hidden).toBe(true);
  });
});

describe('saving', () => {
  it('stores the trimmed key, closes the dialog and shows "connected" and "Edit token"', () => {
    const storage = new MemoryStorage();
    const onChange = jest.fn();
    const settings = new ApiKeySettings(document, asStorage(storage));
    settings.onKeyChange(onChange);
    el('token-button').click();
    typeKey('  sk-ant-1  ');
    submit();

    expect(storage.data.get(API_KEY_STORAGE_NAME)).toBe('sk-ant-1');
    expect(settings.key).toBe('sk-ant-1');
    expect(el<HTMLInputElement>('key-input').value).toBe('');
    expect(el('key-dialog').hidden).toBe(true);
    expect(el('llm-status').textContent).toBe('connected');
    expect(el('llm-status').classList.contains('llm__status--connected')).toBe(true);
    expect(el('token-button').textContent).toBe('Edit token');
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(document.body.textContent).not.toContain('sk-ant-1');
  });

  it('shows the storage error and stays open when the storage is full', () => {
    const onChange = jest.fn();
    const settings = new ApiKeySettings(document, asStorage(fullStorage));
    settings.onKeyChange(onChange);
    el('token-button').click();
    typeKey('sk-ant-1');
    el<HTMLButtonElement>('key-save-button').click();

    expect(el('key-error').hidden).toBe(false);
    expect(el('key-error').textContent).toBe(STORAGE_ERROR_TEXT);
    expect(el('key-dialog').hidden).toBe(false);
    expect(settings.key).toBeNull();
    expect(el('llm-status').textContent).toBe('token missing');
    expect(onChange).not.toHaveBeenCalled();
  });

  it('hides a previous storage error when the dialog is reopened', () => {
    new ApiKeySettings(document, asStorage(fullStorage));
    el('token-button').click();
    typeKey('sk-ant-1');
    el<HTMLButtonElement>('key-save-button').click();
    el('key-cancel-button').click();
    el('token-button').click();

    expect(el('key-error').hidden).toBe(true);
  });
});

describe('with a saved key', () => {
  it('shows "connected" in green and "Edit token" from the start, never the key', () => {
    const settings = new ApiKeySettings(document, asStorage(withKey()));

    expect(settings.key).toBe('sk-ant-secret');
    expect(el('llm-status').textContent).toBe('connected');
    expect(el('token-button').textContent).toBe('Edit token');
    expect(document.body.textContent).not.toContain('sk-ant-secret');
  });

  it('treats a blank stored value as no key', () => {
    const settings = new ApiKeySettings(document, asStorage(withKey('  ')));

    expect(settings.key).toBeNull();
    expect(el('llm-status').textContent).toBe('token missing');
  });

  it('replaces the key: the dialog opens empty with Remove key, Save overwrites', () => {
    const storage = withKey();
    const onChange = jest.fn();
    const settings = new ApiKeySettings(document, asStorage(storage));
    settings.onKeyChange(onChange);
    el('token-button').click();

    expect(el<HTMLInputElement>('key-input').value).toBe('');
    expect(el('key-remove-button').hidden).toBe(false);
    typeKey('sk-ant-new');
    submit();

    expect(settings.key).toBe('sk-ant-new');
    expect(onChange).toHaveBeenCalledTimes(1);
    expect(el('llm-status').textContent).toBe('connected');
  });

  it('removes the key: shows "token missing" and "Set token" again', () => {
    const storage = withKey();
    const onChange = jest.fn();
    const settings = new ApiKeySettings(document, asStorage(storage));
    settings.onKeyChange(onChange);
    el('token-button').click();
    el('key-remove-button').click();

    expect(storage.data.size).toBe(0);
    expect(settings.key).toBeNull();
    expect(el('key-dialog').hidden).toBe(true);
    expect(el('llm-status').textContent).toBe('token missing');
    expect(el('token-button').textContent).toBe('Set token');
    expect(onChange).toHaveBeenCalledTimes(1);
  });

  it('cancel keeps the saved key', () => {
    const storage = withKey();
    const settings = new ApiKeySettings(document, asStorage(storage));
    el('token-button').click();
    typeKey('sk-ant-new');
    el('key-cancel-button').click();

    expect(settings.key).toBe('sk-ant-secret');
  });

  it('keeps the key and shows the storage error when removing fails', () => {
    const failing = {
      getItem: () => 'sk-ant-secret',
      setItem: () => undefined,
      removeItem: () => {
        throw new Error('blocked');
      },
    };
    const onChange = jest.fn();
    const settings = new ApiKeySettings(document, asStorage(failing));
    settings.onKeyChange(onChange);
    el('token-button').click();
    el('key-remove-button').click();

    expect(el('key-error').textContent).toBe(STORAGE_ERROR_TEXT);
    expect(el('key-dialog').hidden).toBe(false);
    expect(settings.key).toBe('sk-ant-secret');
    expect(onChange).not.toHaveBeenCalled();
  });
});

describe('storage unavailable', () => {
  it('starts as "token missing" when reading the storage throws', () => {
    const settings = new ApiKeySettings(document, blockedStorage);

    expect(settings.key).toBeNull();
    expect(el('llm-status').textContent).toBe('token missing');
  });

  it('shows the storage error when saving is blocked', () => {
    new ApiKeySettings(document, blockedStorage);
    el('token-button').click();
    typeKey('sk-ant-1');
    el<HTMLButtonElement>('key-save-button').click();

    expect(el('key-error').textContent).toBe(STORAGE_ERROR_TEXT);
  });
});

describe('while a reply is pending', () => {
  it('disables the token button and re-enables it afterwards', () => {
    const settings = new ApiKeySettings(document, asStorage(new MemoryStorage()));
    settings.setPending(true);
    expect(el<HTMLButtonElement>('token-button').disabled).toBe(true);

    settings.setPending(false);
    expect(el<HTMLButtonElement>('token-button').disabled).toBe(false);
  });

  it('neither saves nor removes while pending', () => {
    const storage = withKey();
    const settings = new ApiKeySettings(document, asStorage(storage));
    el('token-button').click();
    typeKey('sk-ant-new');
    settings.setPending(true);

    expect(el<HTMLButtonElement>('key-save-button').disabled).toBe(true);
    expect(el<HTMLButtonElement>('key-remove-button').disabled).toBe(true);
    submit();
    el('key-remove-button').click();
    expect(storage.data.get(API_KEY_STORAGE_NAME)).toBe('sk-ant-secret');
  });
});
