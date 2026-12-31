# Assistente híbrido de instruções

> **Experimento arquivado.** O aplicativo atual usa instruções locais fixas. O código Android do protótipo está em [experiments/assistant](../experiments/assistant/), fora da compilação. A descrição e os comandos abaixo são históricos. Configurar a URL do proxy não ativa o chat nesta versão.

## Visão geral

O assistente do Momentum TUG usa primeiro uma base local mantida em `docs/assistant/base-instrucoes-assistente.md` e empacotada no APK como asset. Quando `ASSISTANT_PROXY_URL` está configurada, o app tenta consultar um proxy online e usa a resposta local como fallback.

O app nunca contém a chave do OpenRouter. A chave deve ficar somente no backend proxy.

## Configuração Android

Sem URL configurada, o app funciona em modo local:

```powershell
.\gradlew.bat assembleDebug
```

Com o proxy online:

```powershell
.\gradlew.bat assembleDebug -PASSISTANT_PROXY_URL=https://momentum-tug-assistant.<sua-conta>.workers.dev/assistant/query
```

## Proxy OpenRouter Em Cloudflare Workers

O proxy fica em `backend/openrouter-proxy`, roda como Cloudflare Worker e expõe:

- `GET /health`
- `POST /assistant/query`

Variáveis principais:

- `OPENROUTER_API_KEY`: chave do OpenRouter configurada como secret no Cloudflare.
- `OPENROUTER_MODEL`: modelo usado, com padrão `openrouter/free` em `wrangler.toml`.
- `OPENROUTER_SITE_URL`: URL pública opcional do app/proxy.
- `OPENROUTER_APP_NAME`: nome enviado ao OpenRouter, com padrão `Momentum TUG`.

Comandos principais:

```powershell
cd backend/openrouter-proxy
npx wrangler login
npx wrangler secret put OPENROUTER_API_KEY
npx wrangler deploy
```

## Guardrails

O assistente responde apenas sobre instruções e funcionamento do Momentum TUG. Ele não deve fornecer diagnóstico, prognóstico, avaliação de risco, prescrição, conduta clínica ou interpretação individual de paciente.

O app envia ao proxy apenas a pergunta, trechos relevantes do documento-base, a versão do app e até quatro mensagens anteriores da conversa textual. CSVs, dados de sensores e resultados individuais não são enviados nesta versão.
