import { ApiKeySettings } from './api-key-settings.js';
import { ChatApp } from './chat-app.js';

const settings = new ApiKeySettings(document, () => window.localStorage);
new ChatApp(document, (input, init) => window.fetch(input, init), settings);
