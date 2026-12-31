# Protocolo TUG: dados, parâmetros e proposta de contrato servidor↔smartphone

> Documento de especificação da lógica de análise do Timed Up and Go (TUG) hoje embutida no app MomentumTUG, escrito para servir de base a uma futura arquitetura cliente-servidor (o smartphone captura e mostra resultados; um servidor recebe os dados brutos e devolve a análise). Estruturado no mesmo espírito do `fluxo-protocolo-balance.md` (raiz do projeto), que documenta o padrão já usado para o protocolo Balance em outro app da mesma família.
>
> **Escopo simplificado para o próximo app:** o MomentumTUG atual calcula 3 presets de filtro (Rigoroso/Padrão/Flexível, seção 2.2) e deixa o usuário trocar entre eles na tela de resultados. O próximo app **não terá essa escolha** — usa só o preset Padrão, com um único resultado por captura. Este documento já reflete essa decisão: onde o app atual tem 3 variações, aqui aparece apenas 1. As divergências de constante entre este doc e `docs/calculo-pontos-chave.md` (janela A1/A2) também já estão resolvidas: usa-se **1250ms**, não 1500ms.

---

## 0. Visão geral

### Fluxo atual (tudo local, sem servidor)

```
SensorsActivity (captura acel + gyro)
   -> TaskData.setAcelData()/setGyroData()/setEquipmentInfo()  (estado em memória, singleton)
   -> abre ResultsActivity

ResultsActivity
   -> lê CSVs brutos de TaskData
   -> DataTransform.getProcessedGyroData(raw, STD_STABILITY_0, STD_STABILITY_OTHER)  (só o preset Padrão, no próximo app)
   -> DataTransform.getProcessedAcelData(raw, inicioGyro, fimGyro)
   -> updateUI(gyroData, acelData)
        -> GraphView.setData()/setKeyPoints()/setExtraKeyPoints()  (2 gráficos)
        -> displayCalculatedResults()  (campos de texto do relatório)
        -> showTestValidationMessage() (alerta de validação)
   -> exportAndShareAsImage()/exportAndShareAsPdf() (captura a tela inteira como bitmap)
```

Não existe rede: captura, processamento de sinal, geração de gráfico e exibição do relatório acontecem no mesmo processo Android.

### Fluxo alvo (referência: protocolo Balance)

```
Smartphone: captura -> monta CSV(s) -> POST /captures -> POST /captures/{id}/upload
Servidor:   processa (pipeline da seção 2) -> monta metrics.analysis.tug{...} + gráfico
Smartphone: GET /captures/{id} (polling) -> parser específico do TUG -> tela de resultados
```

Este documento cobre exatamente o que precisa atravessar essa fronteira: o que o smartphone coleta (seção 1), os parâmetros do processamento que hoje rodam no app e que migrariam para o servidor (seção 2), o que é "relatório" vs. o que é "dado de gráfico" (seção 3), como os gráficos são montados hoje (seção 4), quais campos viram resultado exibido (seção 5) e uma proposta de contrato de API (seção 6).

Para a fórmula exata de detecção dos pontos-chave (Início, Fim, G1, G2, A1, A2), ver `docs/calculo-pontos-chave.md` — este documento não duplica aquele conteúdo, só aponta divergências relevantes (seção 2.3).

---

## 1. Captura de dados inerciais (o que o smartphone coleta)

**Arquivo:** `app/src/main/java/com/example/momentumtug/ui/SensorsActivity.java`

### 1.1 Sensores e amostragem

- Sensores usados: `Sensor.TYPE_ACCELEROMETER` e `Sensor.TYPE_GYROSCOPE` (`SensorsActivity.java:154-164`).
- Frequência alvo (`inputFrequencia`): 1000 Hz por padrão no código (`SensorsActivity.java:57`); o delay real de registro é `max(1_000_000/inputFrequencia, sensor.getMinDelay())` (`calcularDelay`, `SensorsActivity.java:179-184`) — ou seja, na prática a frequência efetiva é limitada pelo hardware do aparelho, não pelo valor pedido.
- Cada listener (`acelListener`/`gyroListener`, `SensorsActivity.java:186-218`) faz throttling manual: só grava uma amostra se já passou `getIntervaloGravacaoMs() = 1000/inputFrequencia` ms desde a última gravação daquele sensor.
- Tempo de cada amostra é relativo ao início da captura: `tMs = (System.nanoTime() - startTime) / 1_000_000.0`.

### 1.2 Formato do CSV bruto (por sensor)

Cabeçalho fixo, valores brutos do Android (sem conversão de unidade):

```
Tempo, X, Y, Z
```

- Acelerômetro: X/Y/Z em **m/s²** (inclui gravidade — não há remoção de gravidade antes do CSV).
- Giroscópio: X/Y/Z em **rad/s**.
- `Tempo` em milissegundos, formatado com 2 casas decimais (`decimalFormat`, `SensorsActivity.java:103-105`), relativo ao início da captura (não é timestamp absoluto).

Isso é o dado bruto que hoje fica em `TaskData.csvBrutoAcel` / `csvBrutoGyro` e que, numa arquitetura cliente-servidor, seria o payload de upload (equivalente ao `POST /captures/{id}/upload` do Balance) — só que aqui são **duas séries** (accel + gyro), diferente do Balance que só usa acelerômetro.

### 1.3 Sinal de referência e janela de início

- Um beep sonoro é emitido 5000ms após o início da captura (`SensorsActivity.java:143-149`), como referência para o paciente iniciar o movimento.
- Regra de negócio consumida no processamento: o "Início" do movimento só pode ser marcado em timestamps **≥ 4000ms** após o início da captura (`DataTransform.java:386`, ver seção 2.3) — ou seja, há uma folga de ~1s entre o beep e a janela liberada para detecção, absorvendo o tempo de reação do paciente.

### 1.4 Metadados de qualidade da captura e do equipamento

**Arquivo:** `app/src/main/java/com/example/momentumtug/utility/DataManager/SensorDataCollector.java`

Cada sensor tem um `SensorDataCollector` que acumula os deltas de tempo entre amostras e calcula:

- Total de leituras, média (ms e Hz), mínimo, máximo, mediana, Q1, Q3, assimetria, desvio-padrão dos deltas.
- Quantidade e % de leituras cujo intervalo ficou acima do esperado (jitter).

Isso vira texto via `gerarRelatorioCsv()` e compõe o `equipmentInfo` (`SensorsActivity.buildEquipmentInfo()`, `SensorsActivity.java:220-277`): modelo do smartphone, versão do Android, nome/fabricante/versão de cada sensor Android, frequência média (Hz) e desvio-padrão/jitter (Hz) de cada sensor. Isso é armazenado em `TaskData.equipmentInfo` e hoje só aparece como texto na tela de resultados (`tv_equipment_info`).

Numa API nos moldes do Balance, esses campos são o equivalente natural aos metadados do `POST /captures` (`sampleRateHz`, `totalSamples`, etc.) — ver seção 6.

### 1.5 Elemento de UI não conectado (observação)

O `RadioGroup` "Velocidade do passo" (Lenta/Normal/Rápida, `activity_results.xml:118-149`) existe na tela de resultados mas **não está referenciado em nenhum código Java** — não afeta o processamento nem o relatório atual. Não é um dado real do pipeline; é citado aqui só para não ser confundido com um parâmetro funcional ao portar a lógica.

---

## 2. Parâmetros de análise (o que hoje roda no app, candidato a rodar no servidor)

**Arquivo:** `app/src/main/java/com/example/momentumtug/utility/DataManager/DataTransform.java`

### 2.1 Pipeline de pré-processamento

Igual para giroscópio e acelerômetro (`getProcessedGyroData`, `DataTransform.java:46-77`; `getProcessedAcelData`, `DataTransform.java:83-107`):

1. Parse do CSV (`tempo, x, y, z`).
2. Detrend: subtrai a média de cada eixo (x, y, z) sobre toda a série.
3. Magnitude vetorial: `sqrt(x² + y² + z²)`.
4. Interpolação linear para 100 Hz (`interpolate`, `DataTransform.java:184-202`).
5. Filtro passa-baixa (RC de 1ª ordem, `applyLowPassFilter`, `DataTransform.java:204-219`):
   - Giroscópio: cutoff 1.5 Hz.
   - Acelerômetro: cutoff 6.0 Hz.

A normalização [0,1] (`normalizeSeries`) existe no código mas está **comentada/não usada** no pipeline atual (`DataTransform.java:65-66,100-101`).

### 2.2 Segmentação (só para o giroscópio)

- K-means 1D com `KMEANS_STATES = 7` centróides fixos (`calculateKMeansCentroids`, `DataTransform.java:239-276`), 10 iterações.
- Cada amostra recebe o estado do centróide mais próximo (`assignStates`).
- Regra de estabilidade (`applyStabilityRule`, `DataTransform.java:293-307`): um novo estado só "vence" o estado estável anterior depois de se repetir por N amostras seguidas — N depende de o candidato ser o estado 0 (repouso) ou outro.

No app atual (`DataTransform.java:19-29`), esses limiares vêm de 3 presets pré-definidos (Rigoroso/Padrão/Flexível), calculados todos de uma vez e trocáveis por um `RadioGroup` na tela de resultados (`ResultsActivity.java:100-104,113-129`, `activity_results.xml`, `rg_rigor`):

| Nível | `stability0` | `stabilityOther` |
|---|---|---|
| Rigoroso | 10 | 2 |
| **Padrão** | **10** | **5** |
| Flexível | 20 | 5 |

**Decisão para o próximo app:** só o preset **Padrão** (`stability0=10`, `stabilityOther=5`) é usado. Não há 3 níveis, não há `RadioGroup` de filtro na tela de resultados, e cada captura produz um único conjunto de pontos-chave/relatório/gráfico — os presets Rigoroso e Flexível (e todo o mecanismo de recálculo/troca de filtro) ficam fora do escopo.

**Nota de implementação importante (independe da decisão acima):** `TaskData` (`app/.../DataManager/TaskData.java`) expõe getters/setters para `kmeansStates`, `stabilityState0` e `stabilityOther`, mas **esses campos não são lidos por `DataTransform`** — os presets são passados como argumentos explícitos pela `ResultsActivity`, e `KMEANS_STATES` é sempre a constante estática `7`. Só `lookbackStart`/`lookbackEnd` (booleanos) e `lookbackStartSamples`(=4)/`lookbackEndSamples`(=9) de `TaskData` são efetivamente consumidos (`DataTransform.java:393,411`), e hoje ficam sempre nos valores padrão (nenhuma tela os altera). Quem portar esta lógica para o servidor deve tratar `KMEANS_STATES=7`, `stability0=10`, `stabilityOther=5` como constantes fixas do pipeline, e o lookback também como constante fixa (4 / 9 amostras a 100Hz = 40ms / 90ms).

### 2.3 Identificação dos pontos-chave

A fórmula completa (Início, Fim, G0, G1, G2 no giroscópio; A1, A2 no acelerômetro) está documentada em `docs/calculo-pontos-chave.md` — não duplicada aqui. Duas constantes usadas no código de lá valem registro explícito, pois `calculo-pontos-chave.md` não é preciso quanto a elas:

- Janela de busca de A1/A2: **1250 ms** a partir de Início/Fim (`a1EndMs = min(start+1250, end)`, `a2StartMs = max(start, end-1250)`, `DataTransform.java:336-337`) — `calculo-pontos-chave.md` menciona 1500ms, mas **1250ms é o valor confirmado a usar**.
- Distância mínima entre G1 e G2 para serem aceitos como dois picos distintos: **1000 ms** (`minPeakDistanceMs`, `DataTransform.java:444`) — não mencionada no doc de pontos-chave, e confirmado que permanece 1000ms no próximo app.

---

## 3. Dados do relatório vs. dados dos gráficos

### 3.1 Relatório (valores escalares/derivados)

Calculados em `ResultsActivity.displayCalculatedResults()` (`ResultsActivity.java:250-291`) a partir dos pontos-chave (`pInicio`, `pFim`, `pG1`, `pG2` do giroscópio; `pA1`, `pA2` do acelerômetro):

| Campo | Unidade | Fórmula | Casas decimais |
|---|---|---|---|
| Duração total | s | `(Fim − Início) / 1000` | 3 |
| Duração do levantar-se | s | `(A1 − Início) / 1000` | 3 |
| Duração da caminhada de ida | s | `(G1 − A1) / 1000` | 3 |
| Duração da caminhada de volta | s | `(A2 − G1) / 1000` | 3 |
| Duração do sentar-se | s | `(Fim − A2) / 1000` | 3 |
| Pico G1 | rad/s | valor do ponto G1 (magnitude filtrada do giroscópio) | 4 |
| Pico G2 | rad/s | valor do ponto G2 | 4 |
| Pico A1 | m/s² | valor do ponto A1 (magnitude filtrada do acelerômetro) | 4 |
| Pico A2 | m/s² | valor do ponto A2 | 4 |

Mais dois itens textuais/booleanos que também compõem o relatório:

- `equipmentInfo` (seção 1.4) — texto fixo, não recalculado por nível de filtro.
- Validação do teste (`showTestValidationMessage`, `ResultsActivity.java:178-222`) — regras de negócio aplicadas sobre as mesmas durações acima:
  - `standDuration < walkOutDuration` **e** `standDuration < walkBackDuration`;
  - `sitDuration < walkOutDuration` **e** `sitDuration < walkBackDuration`;
  - razão entre a caminhada mais longa e a mais curta `< 2.5`.
  - Resultado: mensagem de texto (vazia se válido, ou "Marcação incorreta dos pontos chave...") + booleano `isValidated`. Se qualquer ponto-chave necessário for `null`, a mensagem é "Não foi possível validar o teste." e a validação não é feita.

No próximo app, com um único preset (seção 2.2), cada campo acima existe **uma única vez por captura** — não há variação por nível de filtro.

### 3.2 Dados dos gráficos

Por gráfico (giroscópio e acelerômetro), independente do relatório textual:

- **Série processada completa**: lista de pontos `(tempo_ms, valor)` pós-pipeline (detrend → magnitude → interpolação 100Hz → filtro passa-baixa) — potencialmente milhares de pontos para um teste de dezenas de segundos.
- **Pontos-chave como marcadores**:
  - Giroscópio: 5 posições fixas `[Início, Fim, G0(interno), G1, G2]` — G0 não é desenhado no gráfico (não tem cor/legenda própria em `GraphView`), mas está disponível na lista.
  - Acelerômetro: 2 posições `[A1, A2]`, mais 2 "pontos extras" (`extraKeyPoints`) = `[Início, Fim]` do giroscópio, redesenhados no gráfico do acelerômetro só como referência visual.

Ou seja: o relatório (seção 3.1) é *derivado* dos mesmos pontos-chave que alimentam os marcadores do gráfico — não são fontes de dado independentes, mas o consumidor (tela) trata como duas seções separadas da UI.

No app atual, os 3 níveis de filtro são pré-calculados e o `RadioGroup` (`rg_rigor`) só troca qual conjunto já calculado é exibido. No próximo app isso não existe: há um único conjunto de série+pontos-chave por gráfico, sem seletor de filtro.

---

## 4. Gráficos montados no resultado

**Arquivos:** `app/src/main/java/com/example/momentumtug/utility/Graphic/GraphView.java`, `app/src/main/res/layout/activity_results.xml:160-181`

Dois gráficos de linha, desenhados por uma `View` customizada (`GraphView`), um logo abaixo do outro na tela:

| Gráfico | Eixo Y | Unidade | Fonte dos dados |
|---|---|---|---|
| Giroscópio | "Vel. Angular (rad/s)" | rad/s | `processedGyro*.points` |
| Acelerômetro | "Aceleração (m/s²)" | m/s² | `processedAcel*.points` |

Características comuns (`GraphView.onDraw`, `GraphView.java:116-243`):

- Eixo X sempre "Tempo (s)", com ticks a cada 1000ms convertidos para segundos.
- Eixo Y com 5 divisões, escala dinâmica: `maxValue = max(valor da série) * 1.1` (mínimo 0.1 para evitar degenerar).
- Linha da série em preto, grade cinza-claro de fundo.
- Marcadores verticais tracejados (sem rótulo na linha — a legenda fica à direita do gráfico), cores fixas por papel semântico:
  - **Giroscópio**: Início = vermelho, Fim = azul, G1 = amarelo (`#FBC02D`), G2 = verde (`#2E7D32`).
  - **Acelerômetro**: Início (vindo do giroscópio) = vermelho, Fim (vindo do giroscópio) = azul, A1 = amarelo, A2 = verde.
- Legenda textual fixa ao lado direito de cada gráfico com esses 4 rótulos e suas cores.

No app atual, a tela de resultados ainda tem o `RadioGroup` "Filtro" (Rigoroso/Padrão/Flexível, `activity_results.xml`, `rg_rigor`) acima dessas informações, que troca qual conjunto pré-calculado os 2 gráficos exibem. **No próximo app esse seletor não existe** (seção 2.2) — os gráficos sempre mostram o único resultado calculado (preset Padrão).

### 4.1 Exportação

`ResultsActivity.showShareOptions()` (`ResultsActivity.java:293-398`) permite exportar a tela inteira (textos + os 2 gráficos) como **PNG** ou **PDF**, via `View.draw()` de um bitmap capturado da `results_content` (com os botões ocultos durante a captura). É uma captura de tela, não uma renderização separada — qualquer versão servidor/cliente precisa decidir como replicar isso (gerar o mesmo layout no cliente a partir dos dados recebidos da API, já que hoje não existe um "gráfico pronto" vindo de fora).

---

## 5. Parâmetros relevantes exibidos como resultado (checklist consolidado)

Tabela-resumo do que a API precisaria devolver, por captura, para reconstruir a tela de resultados do próximo app (preset único, sem seletor de filtro):

| Campo | Tipo | Unidade | Seção |
|---|---|---|---|
| `duracaoTotal` | float | s | 3.1 |
| `duracaoLevantar` | float | s | 3.1 |
| `duracaoCaminhadaIda` | float | s | 3.1 |
| `duracaoCaminhadaVolta` | float | s | 3.1 |
| `duracaoSentar` | float | s | 3.1 |
| `picoG1` | float | rad/s | 3.1 |
| `picoG2` | float | rad/s | 3.1 |
| `picoA1` | float | m/s² | 3.1 |
| `picoA2` | float | m/s² | 3.1 |
| `validado` | bool | — | 3.1 |
| `mensagemValidacao` | string | — | 3.1 |
| `equipmentInfo` | string | — | 1.4 (não varia por filtro) |
| série giroscópio (tempo,valor)[] | array | rad/s | 3.2 |
| série acelerômetro (tempo,valor)[] | array | m/s² | 3.2 |
| pontos-chave giroscópio (Início/Fim/G0/G1/G2) | array de {tempo,valor} nulável | ms / rad/s | 3.2 |
| pontos-chave acelerômetro (A1/A2) | array de {tempo,valor} nulável | ms / m/s² | 3.2 |

Todos os campos acima existem **uma única vez por captura** (sem variação por nível de filtro).

---

## 6. Proposta de contrato de API (referência, não fechada)

> Inspirado no padrão já em produção para o protocolo Balance (ver `fluxo-protocolo-balance.md` e `docs/SENSORA_API_INTEGRACAO.txt` daquele projeto). Aqui é só uma proposta para orientar a implementação — não é um contrato acordado com nenhum backend.

### 6.1 Criação da captura

```
POST /captures
{
  "name": "...",
  "startedAt": "2026-09-16T14:32:00Z",
  "durationSeconds": 12.4,
  "protocolSlug": "tug",
  "patientId": "...",
  "sensors": {
    "accelerometer": { "sampleRateHz": 98.7, "totalSamples": 1220, "jitterHz": 3.2 },
    "gyroscope":     { "sampleRateHz": 99.1, "totalSamples": 1226, "jitterHz": 2.8 }
  },
  "equipmentInfo": { "manufacturer": "...", "model": "...", "androidVersion": "...", ... }
}
-> { "captureId": "...", "uploadUrl": "..." }
```

Diferença chave em relação ao Balance: aqui há **2 sensores** obrigatórios (accel + gyro), não 1.

### 6.2 Upload

```
POST /captures/{id}/upload
multipart: file = CSV combinado ou 2 arquivos (accel.csv, gyro.csv), formato "Tempo,X,Y,Z" por sensor (seção 1.2)
-> { "success": true, "captureId": "...", "status": "PROCESSING" }
```

### 6.3 Resultado (polling)

```
GET /captures/{id}
{
  "status": "READY",
  "metrics": {
    "analysis": {
      "protocolSlug": "tug",
      "analysisVersion": "tug-v1",
      "tug": { /* campos da seção 5, um único conjunto por captura */ }
    }
  }
}
```

Diferente do Balance (e do próprio MomentumTUG atual, que calcula 3 presets), aqui `tug` é um objeto **plano**, sem sub-chaves por nível de filtro — reflete a decisão de manter só o preset Padrão (seção 2.2).

### 6.4 Entrega do gráfico — duas opções

- **Série processada (recomendado, mais fiel ao app atual)**: incluir `serieGyro`, `serieAcel` (arrays tempo/valor) e os pontos-chave, para o app desenhar com sua própria `GraphView` — permite manter zoom, cores e exportação PNG/PDF exatamente como hoje.
- **Imagem pronta**: servidor renderiza e devolve `graphGyro`/`graphAcel` em base64 (análogo ao `graph3` do Balance) — mais simples, mas perde a possibilidade de o app redesenhar/anotar o gráfico. Com um único preset, isso significa só 2 imagens por resultado (não 6 como seria com os 3 presets do app atual).

Como o app já sabe desenhar essa série (seção 4), a opção de série processada é a que menos exige retrabalho de UI.

### 6.5 Checklist para implementar

1. **API**: definir `protocolSlug: "tug"` e o formato de `metrics.analysis.tug` (seção 6.3) com o backend.
2. **Captura**: nenhuma mudança necessária em `SensorsActivity` além de trocar "salvar em `TaskData` local" por "montar payload de upload" — os dados coletados já são os da seção 1.
3. **Processamento**: portar o pipeline da seção 2 (`DataTransform.java`) para o servidor, usando **só o preset Padrão** (`KMEANS_STATES=7`, `stability0=10`, `stabilityOther=5`) e as constantes citadas na seção 2.3 (janela A1/A2 = 1250ms, distância mínima G1/G2 = 1000ms).
4. **Parser no app**: criar um parser análogo ao `RemoteAnalysisParser.parseStaticBalance()` do Balance, mas para `tug`, populando um DTO com os campos da seção 5 (conjunto único, sem sub-chave por filtro).
5. **UI**: a tela de resultados passa a preencher texto e gráficos a partir da resposta da API em vez de rodar `DataTransform` localmente; **remover** o `RadioGroup` de filtro (`rg_rigor`) da tela, já que não há mais níveis para escolher. A exportação PNG/PDF pode ser mantida como está, pois já opera sobre dados já calculados.
