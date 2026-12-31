# Momentum TUG

Aplicativo Android que usa o acelerômetro e o giroscópio do smartphone para registrar e analisar o teste **Timed Up and Go (TUG)**. Além do tempo total, o app mostra os sinais de movimento, os picos detectados e a duração estimada de cada fase.

[Como executar](#como-executar) · [Processamento dos sinais](#processamento-dos-sinais) · [Guia do código](#guia-do-código) · [Assistente e privacidade](#assistente-e-privacidade)

## Da coleta ao resultado

No percurso representado pelo app, a pessoa se levanta de uma cadeira, caminha três metros, gira, retorna à cadeira, gira novamente e se senta.

1. **Rodar o teste** verifica se o aparelho tem os dois sensores necessários.
2. **Iniciar** aciona o cronômetro e a gravação. Após cerca de cinco segundos de repouso, um sinal sonoro marca o momento de começar o movimento.
3. **Encerrar** interrompe a coleta e abre os resultados. É possível comparar os gráficos dos dois sensores, alterar o rigor da detecção e compartilhar a visualização em **PNG ou PDF**.

> Os tempos e eventos são estimativas calculadas a partir dos sinais. O aplicativo apoia o registro do teste e não substitui a avaliação profissional.

## Como executar

Use **JDK 17**, **Android SDK Platform 35** e o Gradle Wrapper incluído no repositório. Para realizar uma coleta, use um smartphone com **Android 8.0 (API 26) ou superior**, acelerômetro e giroscópio.

```sh
git clone https://github.com/Ieo1/momentum-tug.git
cd momentum-tug
```

Abra a pasta no Android Studio, aguarde a sincronização do Gradle e execute o módulo `app` no aparelho. A configuração padrão inclui o [assistente online](#assistente-e-privacidade).

Para gerar um APK de depuração com o assistente **somente local** e executar os testes unitários, use um dos comandos abaixo na raiz do projeto.

**Windows · PowerShell**

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest "-PASSISTANT_PROXY_URL="
```

**Linux e macOS**

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest -PASSISTANT_PROXY_URL=
```

O APK é gerado em `app/build/outputs/apk/debug/app-debug.apk`.

## Processamento dos sinais

O app remove a média de cada eixo, calcula a magnitude vetorial e interpola as séries para **100 Hz**. Essa é a frequência de processamento. A frequência de coleta depende do aparelho e aparece na tela durante a gravação.

| Sinal | Filtro passa-baixa | Eventos estimados |
| --- | --- | --- |
| Giroscópio | 1,5 Hz | Início e fim do movimento e dois picos intermediários (G1 e G2) |
| Acelerômetro | 6 Hz | Picos próximos ao início (A1) e ao fim (A2) do movimento |

O giroscópio delimita o intervalo em que o algoritmo procura os picos do acelerômetro. Para conferir as janelas de busca e os critérios de seleção, consulte o [cálculo dos pontos-chave](docs/calculo-pontos-chave.md).

## Guia do código

| Para revisar | Comece por |
| --- | --- |
| Verificação dos sensores e início do teste | [MainActivity.java](app/src/main/java/com/example/momentumtug/ui/MainActivity.java) |
| Cronômetro, sinal sonoro e captura | [SensorsActivity.java](app/src/main/java/com/example/momentumtug/ui/SensorsActivity.java) |
| Filtragem e detecção de eventos | [DataTransform.java](app/src/main/java/com/example/momentumtug/utility/DataManager/DataTransform.java) |
| Durações, gráficos e exportação | [ResultsActivity.java](app/src/main/java/com/example/momentumtug/ui/ResultsActivity.java) e [GraphView.java](app/src/main/java/com/example/momentumtug/utility/Graphic/GraphView.java) |
| Busca local e comunicação com o proxy | [AssistantKnowledgeBase.java](app/src/main/java/com/example/momentumtug/utility/Assistant/AssistantKnowledgeBase.java) e [AssistantProxyClient.java](app/src/main/java/com/example/momentumtug/utility/Assistant/AssistantProxyClient.java) |

**Cobertura de testes** — O repositório inclui testes de exemplo. Eles não verificam a precisão dos eventos detectados nem as durações calculadas.

## Assistente e privacidade

O assistente responde a dúvidas sobre o procedimento e o uso do aplicativo. O APK inclui uma [base de instruções](docs/assistant/base-instrucoes-assistente.md) para consultas locais quando o proxy está desativado ou indisponível.

O arquivo [gradle.properties](gradle.properties) define uma URL de proxy por padrão. Ao consultar o serviço online, o app envia a pergunta, o histórico da conversa, trechos da base de instruções e a versão do aplicativo. As séries dos sensores não fazem parte dessa requisição. Evite incluir dados pessoais nas perguntas.

Para usar seu próprio serviço, consulte a [configuração do assistente híbrido](docs/assistente-hibrido.md) e o [guia do proxy em Cloudflare Workers](backend/openrouter-proxy/README.md). Mantenha a chave do OpenRouter apenas no servidor.
