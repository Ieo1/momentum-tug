# Cálculo dos pontos-chave: Início, Fim, G1, G2, A1 e A2

## Pipeline de pré-processamento

Tanto para giroscópio quanto para acelerômetro, o app aplica:
1. Parse do CSV (`tempo, x, y, z`)
2. Detrend (remove média por eixo)
3. Magnitude vetorial `sqrt(x² + y² + z²)`
4. Interpolação para 100 Hz
5. Filtro passa-baixa
   - Giroscópio: 1.5 Hz
   - Acelerômetro: 6.0 Hz

## Início do movimento (Gyro)

É identificado quando a sequência de estados estáveis sai do estado 0 (repouso) para qualquer estado maior que 0.

Regra:
- encontrar o primeiro índice `i` tal que `stableStates[i-1] == 0 && stableStates[i] > 0`
- opcionalmente aplicar *lookback* (`TaskData`) para recuar alguns samples

Regra adicional:
- o Início só pode ser marcado em timestamps **>= 4000 ms** após o início da captura

## Fim do movimento (Gyro)

É identificado ao percorrer os estados estáveis de trás para frente, no primeiro retorno para o estado 0 (repouso).

Regra:
- encontrar, de trás para frente, o primeiro índice `i` tal que `stableStates[i] == 0 && stableStates[i-1] > 0`
- opcionalmente aplicar *lookback* (`TaskData`) para recuar alguns samples

## G1 e G2 (Gyro)

Após detectar Início e Fim:
1. o algoritmo busca o primeiro pico local após o Início (`g0`)
2. a partir de `g0+1` até o Fim, encontra todos os picos locais
3. seleciona os dois maiores picos por amplitude
4. ordena cronologicamente

Resultado:
- `G1` = primeiro pico (no tempo) entre os dois maiores
- `G2` = segundo pico (no tempo) entre os dois maiores

## A1 e A2 (Acelerômetro)

São detectados no intervalo temporal delimitado por Início/Fim do giroscópio.

Passos:
1. `A1`: procurar picos locais no intervalo `[Início, Início + 1500 ms]` e escolher o de maior amplitude
2. `A2`: procurar picos locais no intervalo `[Fim - 1500 ms, Fim]` e escolher o de maior amplitude

Resultado:
- `A1` = maior pico na janela inicial de 1500 ms após o Início
- `A2` = maior pico na janela final de 1500 ms antes do Fim

Se não houver pico local em alguma janela, o respectivo ponto fica nulo.

## Mapeamento usado na tela de resultados

- Giroscópio (`keyPoints`):
  - `[0]` Início
  - `[1]` Fim
  - `[2]` G0 (interno)
  - `[3]` G1
  - `[4]` G2
- Acelerômetro (`keyPoints`):
  - `[0]` A1
  - `[1]` A2
