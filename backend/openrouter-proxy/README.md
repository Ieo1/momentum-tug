# Momentum TUG Assistant Proxy

> Este serviço pertence ao [protótipo de assistente](../../docs/assistente-hibrido.md). O aplicativo atual não usa o proxy.

Proxy Cloudflare Worker para manter a chave do OpenRouter fora do APK.

## Endpoints

- `GET /health`
- `POST /assistant/query`

Exemplo de request:

```json
{
  "question": "Como fazer o teste?",
  "context": "Trechos relevantes do documento-base local",
  "appVersion": "1.0",
  "history": [
    { "role": "user", "content": "O que é o TUG?" },
    { "role": "assistant", "content": "O TUG é..." }
  ]
}
```

Exemplo de resposta:

```json
{
  "answer": "Resposta textual em português",
  "source": "online",
  "model": "openrouter/free"
}
```

## Configuração Cloudflare

1. Instale ou use o Wrangler via `npx`.
2. Faça login: `npx wrangler login`.
3. Configure o secret da chave:

```powershell
npx wrangler secret put OPENROUTER_API_KEY
```

4. Ajuste `OPENROUTER_MODEL` em `wrangler.toml` se quiser trocar o modelo. O padrão é `openrouter/free`.
5. Publique:

```powershell
npx wrangler deploy
```

6. Compile o app Android apontando para a URL gerada:

```powershell
.\gradlew.bat assembleDebug -PASSISTANT_PROXY_URL=https://momentum-tug-assistant.<sua-conta>.workers.dev/assistant/query
```

Se `ASSISTANT_PROXY_URL` ficar vazia, o app funciona apenas com o fallback local.

## Execução Local Do Worker

Crie uma cópia local de `.dev.vars.example` chamada `.dev.vars` e preencha a chave.

```powershell
npx wrangler dev
```

O Wrangler exibirá a URL local para testar `/health` e `/assistant/query`.

## Privacidade

O proxy não registra perguntas nem contexto. Os logs contêm apenas status técnico e latência.

O app envia apenas pergunta, trechos relevantes da base local, versão do app e até quatro mensagens anteriores da conversa textual. CSVs, séries de sensores, resultados individuais e dados pessoais não devem ser enviados nesta versão.
