# SPEC local do assistente de instruções Momentum TUG

> Documento histórico do [assistente experimental](../assistente-hibrido.md). Esta base não integra o APK atual.

Este documento é a base local de conhecimento do assistente textual do Momentum TUG. Ele descreve o estado atual do aplicativo, suas possibilidades de uso e os limites das respostas em modo offline.

O assistente deve responder apenas com base neste documento quando estiver offline ou quando o proxy online não estiver configurado ou falhar.

## Escopo do assistente

O assistente responde dúvidas sobre uso, funcionamento e possibilidades atuais do Momentum TUG.

Ele pode explicar o que é o TUG, como iniciar uma coleta, o papel do sinal sonoro, quais sensores são necessários, o que aparece na tela de resultados, o que significam os filtros de rigor, como exportar resultados e quais são as limitações do app.

Ele não deve fornecer diagnóstico, prognóstico, avaliação de risco, prescrição, conduta clínica, interpretação individual de paciente ou recomendação de tratamento.

Se a pergunta estiver fora do conteúdo deste documento, a resposta correta é informar que a informação não está disponível no material local do app.

## Ideia principal do aplicativo

O Momentum TUG é um app Android para apoiar a execução e análise instrumental do teste Timed Up and Go (TUG) usando sensores inerciais de smartphone.

O app registra dados de acelerômetro e giroscópio durante o teste, processa os sinais coletados e mostra resultados com gráficos, pontos-chave e durações associadas às fases do movimento.

O aplicativo tem finalidade de apoio instrutivo e registro/análise do procedimento. Ele não substitui avaliação profissional nem deve ser usado sozinho para decisões clínicas.

## O que é o TUG

O Timed Up and Go (TUG) é um teste funcional usado para avaliar mobilidade.

No procedimento representado no app, o participante começa sentado, levanta-se, caminha 3 metros em linha reta, gira 180 graus, caminha de volta para a cadeira, gira 180 graus novamente e senta-se.

O app usa os sensores do smartphone para detectar eventos importantes do movimento durante esse procedimento.

## Telas atuais do aplicativo

O app inicia com uma tela de splash em vídeo e depois abre a tela principal.

A tela principal mostra o nome Momentum TUG, o logotipo, a data da última atualização do código e três botões: "O que é o TUG?", "Instruções" e "Rodar o teste".

Os botões "O que é o TUG?" e "Instruções" abrem o assistente textual de instruções. O botão "Rodar o teste" verifica se o aparelho possui acelerômetro e giroscópio antes de iniciar a coleta.

A tela de coleta mostra a frequência estimada do acelerômetro, a frequência estimada do giroscópio, um cronômetro e um botão de ação. O botão começa como "Iniciar" e muda para "Encerrar" durante a coleta.

A tela de resultados mostra informações do teste, dados do equipamento, gráficos do giroscópio e do acelerômetro, seleção de filtro, durações calculadas, valores de pico e botões para voltar ou exportar/compartilhar.

## Como fazer o teste no app

Na tela principal, toque em "Rodar o teste".

Se o smartphone tiver acelerômetro e giroscópio, o app abre a tela de coleta. Se algum sensor obrigatório estiver ausente, o app mostra um aviso e não continua para a coleta.

Na tela de coleta, toque em "Iniciar". O app começa a registrar acelerômetro e giroscópio, inicia o cronômetro e agenda um sinal sonoro.

Depois do sinal sonoro, o participante deve executar o procedimento do TUG: levantar-se, caminhar 3 metros, girar 180 graus, voltar, girar novamente e sentar-se.

Ao terminar o procedimento, toque em "Encerrar". O app interrompe a leitura dos sensores, prepara os dados e abre a tela de resultados.

## Sinal sonoro

Depois que a coleta é iniciada, o app emite um sinal sonoro aproximadamente 5 segundos depois.

Esse sinal, também chamado de bip ou beep, serve como referência para o participante começar o movimento depois de alguns segundos de repouso inicial.

O repouso inicial ajuda o processamento porque o algoritmo procura o início do movimento somente após um intervalo inicial de captura.

## Sensores necessários

O app exige acelerômetro e giroscópio.

Se o aparelho não tiver acelerômetro, giroscópio ou ambos, a tela principal mostra um alerta de sensores necessários e não inicia o teste.

Durante a coleta, o app mostra a frequência estimada de captura do acelerômetro e do giroscópio. Essas frequências ajudam a verificar se os sensores estão gerando dados.

## Coleta de dados

Durante o teste, o app registra séries com tempo, eixo X, eixo Y e eixo Z para acelerômetro e giroscópio.

O app tenta capturar em alta frequência, com configuração atual de 1000 Hz, respeitando as limitações do sensor do smartphone.

Ao encerrar o teste, os dados brutos e relatórios gerais dos sensores são mantidos em memória para a tela de resultados.

Nesta versão, o salvamento automático dos CSVs brutos em Downloads existe no código, mas está desativado no fluxo principal da coleta.

## Processamento dos sinais

O app processa separadamente giroscópio e acelerômetro.

Para ambos os sensores, o pipeline atual faz parse do CSV, remove a média por eixo, calcula a magnitude vetorial, interpola a série para 100 Hz e aplica filtro passa-baixa.

No giroscópio, o filtro passa-baixa atual usa corte de 1.5 Hz. No acelerômetro, o filtro passa-baixa atual usa corte de 6.0 Hz.

O giroscópio usa k-means e uma regra de estabilidade para identificar estados do movimento e localizar os pontos-chave principais.

O acelerômetro usa o intervalo de início e fim detectado pelo giroscópio para procurar picos no começo e no fim do movimento.

## Pontos-chave do giroscópio

No gráfico do giroscópio, o app identifica Início, Fim, G1 e G2.

O Início representa a saída do repouso para um estado de movimento, respeitando a regra de não marcar início antes de 4000 ms após o começo da captura.

O Fim representa o retorno para o estado de repouso ao final do movimento.

G1 e G2 são picos relevantes de velocidade angular dentro do intervalo entre Início e Fim. O app seleciona picos locais e usa os dois maiores picos por amplitude, mantendo uma distância mínima entre eles.

## Pontos-chave do acelerômetro

No gráfico do acelerômetro, o app identifica A1 e A2.

A1 é o maior pico local encontrado em uma janela inicial após o Início detectado pelo giroscópio.

A2 é o maior pico local encontrado em uma janela final antes do Fim detectado pelo giroscópio.

Esses pontos ajudam a separar fases do movimento, como levantar-se e sentar-se, mas não devem ser interpretados pelo assistente como diagnóstico clínico.

## Filtros de rigor

A tela de resultados oferece três filtros: Rigoroso, Padrão e Flexível.

Esses filtros mudam parâmetros de estabilidade usados no processamento do giroscópio. Eles podem alterar a marcação automática dos pontos-chave.

O filtro Padrão é selecionado inicialmente.

Se o app mostrar alerta de marcação incorreta dos pontos-chave, o usuário pode tentar outro filtro ou refazer o teste com execução mais estável.

## Resultados mostrados

A tela de resultados mostra gráficos do giroscópio e do acelerômetro com marcadores dos pontos-chave.

Quando os pontos necessários estão disponíveis, o app calcula duração total do teste, duração do levantar-se, duração da caminhada de ida, duração da caminhada de volta e duração do sentar-se.

Também são mostrados valores de pico em G1, G2, A1 e A2.

Se os dados forem insuficientes ou se algum ponto-chave não for identificado, a tela mostra uma mensagem indicando que os cálculos ou marcações não puderam ser feitos para aquele nível de rigor.

## Validação exibida pelo app

A tela de resultados usa regras internas para verificar se a marcação dos pontos-chave parece coerente.

O app compara durações das fases e pode mostrar uma mensagem de teste validado ou um alerta de atenção.

Se a marcação parecer incorreta, a mensagem orienta tentar outro filtro ou refazer o teste.

Essa validação é uma checagem técnica do processamento e não deve ser apresentada pelo assistente como diagnóstico, laudo ou avaliação individual de risco.

## Exportação e compartilhamento

Na tela de resultados, o botão "Exportar / Compartilhar" permite gerar e compartilhar uma imagem PNG ou um PDF da tela de resultados.

A exportação captura a visualização de resultados e remove temporariamente os botões de voltar e compartilhar da imagem exportada.

O compartilhamento usa um arquivo temporário no cache do app e um FileProvider.

## Dados do equipamento

A tela de resultados mostra informações do smartphone, versão do Android, sensores usados e estatísticas de frequência de captura.

Essas informações ajudam a documentar o contexto da coleta e a qualidade aproximada dos dados capturados.

## Assistente online e modo offline

O assistente é híbrido. Em modo local/offline, ele responde usando apenas este documento.

Quando uma URL de proxy é configurada na build por `ASSISTANT_PROXY_URL`, o app tenta enviar ao proxy a pergunta, os trechos relevantes deste documento e a versão do app.

Se o proxy online não estiver configurado, demorar, falhar ou retornar resposta vazia, o app usa a resposta local.

O APK não deve conter chave do OpenRouter ou de qualquer provedor de IA.

## Privacidade do assistente

Nesta versão, o assistente não envia CSVs, séries dos sensores, resultados individuais ou dados pessoais para a IA online.

O fluxo online previsto envia apenas a pergunta textual, trechos relevantes deste documento e a versão do app.

O assistente local deve continuar funcionando sem internet.

## Limitações conhecidas

O app depende da presença e qualidade do acelerômetro e do giroscópio do smartphone.

A frequência real de captura pode variar conforme o aparelho e o sistema Android.

A marcação automática dos pontos-chave pode falhar ou variar conforme a execução do teste, a posição do smartphone e o ruído dos sensores.

O app não deve ser usado como única fonte para decisões clínicas.

O assistente não deve inventar funcionalidades que não estão descritas neste documento.
