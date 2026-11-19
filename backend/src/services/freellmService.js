const logger = require('../config/logger');

const DEFAULT_BASE_URL = 'http://127.0.0.1:31415/v1';
const DEFAULT_MODEL = 'claude-sonnet-4-5';
const DEFAULT_TIMEOUT_MS = 45000;

function getConfig() {
  return {
    baseURL: (process.env.FREELLM_BASE_URL || DEFAULT_BASE_URL).replace(/\/+$/, ''),
    apiKey: (process.env.FREELLM_API_KEY || '').trim(),
    model: process.env.FREELLM_MODEL || DEFAULT_MODEL,
    enabled: String(process.env.FREELLM_CHATBOT_ENABLED || 'true').toLowerCase() !== 'false',
    timeoutMs: Number(process.env.FREELLM_TIMEOUT_MS || DEFAULT_TIMEOUT_MS),
  };
}

function isEnabled() {
  const config = getConfig();
  return Boolean(config.enabled && config.apiKey);
}

async function chatCompletion(messages, options = {}) {
  const config = getConfig();
  if (!config.apiKey) {
    throw new Error('FREELLM_API_KEY is not configured');
  }

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), config.timeoutMs);

  try {
    const response = await fetch(`${config.baseURL}/chat/completions`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${config.apiKey}`,
      },
      body: JSON.stringify({
        model: options.model || config.model,
        messages,
        max_tokens: options.maxTokens || 600,
        temperature: options.temperature ?? 0.4,
        stream: false,
      }),
      signal: controller.signal,
    });

    const raw = await response.text();
    let payload = null;
    try {
      payload = raw ? JSON.parse(raw) : null;
    } catch {
      payload = null;
    }

    if (!response.ok) {
      const detail = payload?.error?.message || raw.slice(0, 300) || response.statusText;
      throw new Error(`FreeLLMAPI ${response.status}: ${detail}`);
    }

    const content = payload?.choices?.[0]?.message?.content;
    if (!content || typeof content !== 'string') {
      throw new Error('FreeLLMAPI returned an empty completion');
    }
    return content.trim();
  } finally {
    clearTimeout(timer);
  }
}

async function complete(prompt, systemPrompt, options = {}) {
  const messages = [];
  if (systemPrompt) messages.push({ role: 'system', content: systemPrompt });
  messages.push({ role: 'user', content: prompt });
  return chatCompletion(messages, options);
}

module.exports = {
  getConfig,
  isEnabled,
  chatCompletion,
  complete,
};
