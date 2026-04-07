const OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions";
const DEFAULT_MODEL = "openrouter/free";
const MAX_BODY_BYTES = 32 * 1024;
const REQUEST_TIMEOUT_MS = 12000;
const MAX_HISTORY_MESSAGES = 4;

const SYSTEM_INSTRUCTIONS = `
Você é um assistente de instruções do Momentum TUG.
Responda apenas com base no contexto fornecido pelo app.
Não dê diagnóstico, prognóstico, prescrição, conduta clínica, avaliação de risco ou interpretação individual de paciente.
Se a resposta não estiver no contexto, diga que a informação não está disponível no material do app.
Seja claro, breve e responda em português.
`.trim();

const JSON_HEADERS = {
  "Content-Type": "application/json; charset=utf-8",
  "Cache-Control": "no-store",
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type"
};

export default {
  async fetch(request, env) {
    const startedAt = Date.now();
    const url = new URL(request.url);

    try {
      if (request.method === "OPTIONS") {
        return new Response(null, { status: 204, headers: JSON_HEADERS });
      }

      if (request.method === "GET" && url.pathname === "/health") {
        return sendJson(200, { ok: true });
      }

      if (request.method !== "POST" || url.pathname !== "/assistant/query") {
        return sendJson(404, { error: "not_found" });
      }

      const body = await readJsonBody(request);
      const question = normalizeInput(body.question, 1000);
      const context = normalizeInput(body.context, 8000);
      const appVersion = normalizeInput(body.appVersion, 100);
      const history = sanitizeHistory(body.history);

      if (!question || !context) {
        return sendJson(400, { error: "question_and_context_are_required" });
      }

      const model = normalizeInput(env.OPENROUTER_MODEL, 120) || DEFAULT_MODEL;
      const answer = await askOpenRouter({
        apiKey: env.OPENROUTER_API_KEY,
        model,
        question,
        context,
        appVersion,
        history,
        siteUrl: env.OPENROUTER_SITE_URL,
        appName: env.OPENROUTER_APP_NAME
      });

      console.info("assistant_query", JSON.stringify({
        status: "ok",
        latencyMs: Date.now() - startedAt
      }));

      return sendJson(200, {
        answer,
        source: "online",
        model
      });
    } catch (error) {
      console.warn("assistant_query", JSON.stringify({
        status: "error",
        latencyMs: Date.now() - startedAt,
        message: error instanceof Error ? error.message : "unknown_error"
      }));

      return sendJson(error.statusCode || 502, {
        error: "assistant_unavailable"
      });
    }
  }
};

async function askOpenRouter({ apiKey, model, question, context, appVersion, history, siteUrl, appName }) {
  if (!apiKey) {
    const error = new Error("OPENROUTER_API_KEY is not configured");
    error.statusCode = 500;
    throw error;
  }

  const controller = new AbortController();
  const timeoutId = setTimeout(() => controller.abort("openrouter_timeout"), REQUEST_TIMEOUT_MS);

  try {
    const response = await fetch(OPENROUTER_URL, {
      method: "POST",
      signal: controller.signal,
      headers: buildOpenRouterHeaders({ apiKey, siteUrl, appName }),
      body: JSON.stringify({
        model,
        temperature: 0.2,
        messages: [
          {
            role: "system",
            content: SYSTEM_INSTRUCTIONS
          },
          ...history,
          {
            role: "user",
            content: [
              `Versão do app: ${appVersion || "não informada"}`,
              `Pergunta atual do usuário:\n${question}`,
              `Contexto autorizado:\n${context}`
            ].join("\n\n")
          }
        ]
      })
    });

    const responseText = await response.text();
    if (!response.ok) {
      const error = new Error(`OpenRouter HTTP ${response.status}`);
      error.statusCode = response.status === 429 ? 429 : 502;
      throw error;
    }

    const data = JSON.parse(responseText);
    const answer = data?.choices?.[0]?.message?.content?.trim();
    if (!answer) {
      throw new Error("OpenRouter returned an empty answer");
    }

    return answer;
  } finally {
    clearTimeout(timeoutId);
  }
}

async function readJsonBody(request) {
  const text = await request.text();
  if (new TextEncoder().encode(text).length > MAX_BODY_BYTES) {
    const error = new Error("Request body too large");
    error.statusCode = 413;
    throw error;
  }

  try {
    return text ? JSON.parse(text) : {};
  } catch (error) {
    error.statusCode = 400;
    throw error;
  }
}

function sanitizeHistory(value) {
  if (!Array.isArray(value)) return [];

  return value
    .slice(-MAX_HISTORY_MESSAGES)
    .map((item) => ({
      role: normalizeRole(item?.role),
      content: normalizeInput(item?.content, 800)
    }))
    .filter((item) => item.role && item.content);
}

function normalizeRole(role) {
  if (role !== "user" && role !== "assistant") return "";
  return role;
}

function normalizeInput(value, maxLength) {
  if (typeof value !== "string") return "";
  return value.trim().slice(0, maxLength);
}

function buildOpenRouterHeaders({ apiKey, siteUrl, appName }) {
  const headers = {
    "Authorization": `Bearer ${apiKey}`,
    "Content-Type": "application/json"
  };

  const referer = normalizeInput(siteUrl, 500);
  if (referer) {
    headers["HTTP-Referer"] = referer;
  }

  headers["X-Title"] = normalizeInput(appName, 120) || "Momentum TUG";
  return headers;
}

function sendJson(statusCode, payload) {
  return new Response(JSON.stringify(payload), {
    status: statusCode,
    headers: JSON_HEADERS
  });
}
