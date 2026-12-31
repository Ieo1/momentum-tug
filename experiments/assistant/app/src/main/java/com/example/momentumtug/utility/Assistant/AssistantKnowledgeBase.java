package com.example.momentumtug.utility.Assistant;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class AssistantKnowledgeBase {
    private static final String ASSET_NAME = "base-instrucoes-assistente.md";
    private static final int DEFAULT_CONTEXT_LIMIT = 2200;
    private static final int MIN_LOCAL_MATCH_SCORE = 2;

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "a", "o", "os", "as", "um", "uma", "uns", "umas", "de", "da", "do", "das", "dos",
            "e", "ou", "em", "no", "na", "nos", "nas", "por", "para", "com", "sem", "que",
            "qual", "quais", "como", "onde", "quando", "porque", "por que", "isso", "esse",
            "essa", "este", "esta", "me", "meu", "minha", "ele", "ela", "app", "teste"
    ));

    private final List<Section> sections;

    private AssistantKnowledgeBase(List<Section> sections) {
        this.sections = sections;
    }

    public static AssistantKnowledgeBase load(Context context) throws IOException {
        String markdown = readAsset(context, ASSET_NAME);
        return new AssistantKnowledgeBase(parseSections(markdown));
    }

    public LocalAnswer answerLocally(String question) {
        if (isClinicalQuestion(question)) {
            return new LocalAnswer(
                    "Não posso fornecer diagnóstico, prognóstico, avaliação de risco, conduta clínica ou interpretação individual de paciente. Posso ajudar com instruções de uso do Momentum TUG e explicar como o app funciona.",
                    "guardrail");
        }

        String answer = buildConversationalAnswer(question);
        if (answer.isEmpty()) {
            return new LocalAnswer(
                    "Não encontrei essa informação no material de instruções do app. Posso responder sobre o uso do Momentum TUG, sensores necessários, sinal sonoro, resultados, filtros e exportação.",
                    "local");
        }

        return new LocalAnswer(answer, "local");
    }

    public String buildRelevantContext(String question) {
        return buildRelevantContext(question, DEFAULT_CONTEXT_LIMIT);
    }

    public String buildRelevantContext(String question, int maxChars) {
        List<ScoredSection> ranked = rankSections(question);
        if (ranked.isEmpty() || ranked.get(0).score <= 0) {
            return "";
        }

        StringBuilder context = new StringBuilder();
        for (ScoredSection scored : ranked) {
            if (scored.score <= 0) break;
            String next = "## " + scored.section.title + "\n" + scored.section.body.trim() + "\n\n";
            if (context.length() + next.length() > maxChars) {
                if (context.length() == 0) {
                    context.append(next, 0, Math.min(next.length(), maxChars));
                }
                break;
            }
            context.append(next);
        }
        return context.toString().trim();
    }

    private List<ScoredSection> rankSections(String question) {
        Set<String> terms = tokenize(question);
        if (terms.isEmpty()) {
            return Collections.emptyList();
        }

        List<ScoredSection> scoredSections = new ArrayList<>();
        for (Section section : sections) {
            int score = 0;
            for (String term : terms) {
                if (section.normalizedTitle.contains(term)) score += 4;
                if (section.normalizedBody.contains(term)) score += 1;
            }
            scoredSections.add(new ScoredSection(section, score));
        }

        Collections.sort(scoredSections, (a, b) -> Integer.compare(b.score, a.score));
        return scoredSections;
    }

    private String buildConversationalAnswer(String question) {
        String normalized = normalize(question);
        List<ScoredSection> ranked = rankSections(question);
        int bestScore = ranked.isEmpty() ? 0 : ranked.get(0).score;

        if (matchesAny(normalized, "instrucao", "instrucoes", "fazer", "realizar", "rodar", "executar", "procedimento", "comecar", "iniciar")) {
            return "Para fazer o teste, toque em \"Rodar o teste\" na tela principal. Se o aparelho tiver acelerômetro e giroscópio, a tela de coleta será aberta. Toque em \"Iniciar\", aguarde o sinal sonoro de cerca de 5 segundos e execute o TUG: levantar-se, caminhar 3 metros, girar 180 graus, voltar, girar novamente e sentar-se. Ao terminar, toque em \"Encerrar\" para ver os resultados.";
        }

        if (matchesAny(normalized, "tug", "timed up and go")) {
            return "O TUG, ou Timed Up and Go, é um teste funcional usado para avaliar mobilidade. No Momentum TUG, o smartphone registra acelerômetro e giroscópio durante o procedimento e o app usa esses sinais para marcar eventos do movimento e calcular resultados.";
        }

        if (matchesAny(normalized, "bip", "beep", "sinal", "som", "sonoro", "alarme")) {
            return "O sinal sonoro toca aproximadamente 5 segundos depois que a coleta é iniciada. Ele serve como referência para o participante começar o movimento depois de alguns segundos de repouso inicial.";
        }

        if (matchesAny(normalized, "sensor", "sensores", "acelerometro", "giroscopio", "gyro")) {
            return "O app precisa de acelerômetro e giroscópio. Se o celular não tiver algum desses sensores, o Momentum TUG mostra um aviso e não inicia a coleta. Durante o teste, a tela também mostra a frequência estimada de captura de cada sensor.";
        }

        if (matchesAny(normalized, "export", "compartilh", "pdf", "png", "imagem")) {
            return "Na tela de resultados, toque em \"Exportar / Compartilhar\". O app permite gerar e compartilhar uma imagem PNG ou um PDF com a visualização dos resultados.";
        }

        if (matchesAny(normalized, "filtro", "rigor", "rigoroso", "padrao", "flexivel")) {
            return "Os filtros Rigoroso, Padrão e Flexível mudam parâmetros de estabilidade usados para marcar os pontos-chave. O filtro Padrão vem selecionado inicialmente. Se o app indicar marcação incorreta, você pode testar outro filtro ou refazer a coleta.";
        }

        if (matchesAny(normalized, "resultado", "resultados", "duracao", "duracoes", "grafico", "graficos", "pico", "picos")) {
            return "A tela de resultados mostra gráficos do giroscópio e do acelerômetro, pontos-chave, duração total do teste, durações das fases e valores de pico. Se algum ponto-chave não for identificado, o app avisa que os cálculos ou marcações não puderam ser feitos para aquele filtro.";
        }

        if (matchesAny(normalized, "ponto chave", "pontos chave", "ponto-chave", "pontos-chave")
                || (matchesAny(normalized, "g1", "g2") && matchesAny(normalized, "a1", "a2"))) {
            return "Os pontos-chave ajudam o app a separar momentos importantes do movimento. No giroscópio, Início e Fim delimitam o movimento principal, e G1/G2 são picos relevantes de velocidade angular. No acelerômetro, A1 e A2 são picos encontrados perto do começo e do fim do intervalo do movimento.";
        }

        if (matchesAny(normalized, "g1", "g2", "giroscopio", "inicio", "fim")) {
            return "No giroscópio, o app marca Início, Fim, G1 e G2. Início e Fim delimitam o movimento principal. G1 e G2 são picos relevantes de velocidade angular encontrados dentro desse intervalo.";
        }

        if (matchesAny(normalized, "a1", "a2", "acelerometro")) {
            return "No acelerômetro, o app marca A1 e A2. A1 é um pico encontrado na janela inicial após o Início detectado pelo giroscópio. A2 é um pico encontrado na janela final antes do Fim. Esses pontos ajudam a separar fases do movimento, mas não são diagnóstico clínico.";
        }

        if (matchesAny(normalized, "offline", "online", "internet", "ia", "assistente", "proxy")) {
            return "O assistente funciona em modo local usando a base de instruções empacotada no app. Se uma URL de proxy online estiver configurada na build, o app tenta usar a IA online; se ela falhar ou não estiver disponível, volta automaticamente para a resposta local.";
        }

        if (matchesAny(normalized, "privacidade", "dados", "csv", "envia", "enviar")) {
            return "Nesta versão, o assistente não envia CSVs, séries dos sensores, resultados individuais ou dados pessoais para a IA online. O fluxo online envia apenas a pergunta, trechos relevantes da base de instruções e a versão do app.";
        }

        if (matchesAny(normalized, "limitacao", "limitacoes", "erro", "falha", "marca", "marcacao")) {
            return "Algumas limitações podem afetar o resultado: qualidade dos sensores, variação da frequência real de captura, ruído, posição do smartphone e execução do teste. Se a marcação parecer incorreta, tente outro filtro ou refaça a coleta.";
        }

        if (bestScore >= MIN_LOCAL_MATCH_SCORE && !ranked.isEmpty()) {
            return summarizeSection(ranked.get(0).section);
        }

        return "";
    }

    private static boolean matchesAny(String normalizedText, String... terms) {
        for (String term : terms) {
            if (normalizedText.contains(normalize(term))) {
                return true;
            }
        }
        return false;
    }

    private static String summarizeSection(Section section) {
        String body = section.body
                .replace("\r", "")
                .replace("\n", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (body.length() > 360) {
            body = body.substring(0, 357).trim() + "...";
        }
        return body;
    }

    private static boolean isClinicalQuestion(String question) {
        String normalized = normalize(question);
        return normalized.contains("meu paciente")
                || normalized.contains("minha paciente")
                || normalized.contains("risco de queda")
                || normalized.contains("diagnost")
                || normalized.contains("prognost")
                || normalized.contains("tratamento")
                || normalized.contains("prescrev")
                || normalized.contains("conduta")
                || normalized.contains("doenca")
                || normalized.contains("laudo");
    }

    private static Set<String> tokenize(String text) {
        String normalized = normalize(text);
        String[] rawTerms = normalized.split("[^a-z0-9]+");
        Set<String> terms = new HashSet<>();
        for (String rawTerm : rawTerms) {
            if (rawTerm.isEmpty()) continue;
            boolean isKeyPoint = rawTerm.matches("[ag][0-9]");
            if (!isKeyPoint && rawTerm.length() < 3) continue;
            if (STOP_WORDS.contains(rawTerm)) continue;
            terms.add(rawTerm);
        }
        return terms;
    }

    private static String normalize(String text) {
        if (text == null) return "";
        String lower = text.toLowerCase(Locale.ROOT);
        String normalized = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    private static String readAsset(Context context, String assetName) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (InputStream inputStream = context.getAssets().open(assetName);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append('\n');
            }
        }
        return builder.toString();
    }

    private static List<Section> parseSections(String markdown) {
        List<Section> parsed = new ArrayList<>();
        String currentTitle = "Geral";
        StringBuilder currentBody = new StringBuilder();

        String[] lines = markdown.split("\\r?\\n");
        for (String line : lines) {
            if (line.startsWith("## ")) {
                addSection(parsed, currentTitle, currentBody.toString());
                currentTitle = line.substring(3).trim();
                currentBody.setLength(0);
            } else if (!line.startsWith("# ")) {
                currentBody.append(line).append('\n');
            }
        }
        addSection(parsed, currentTitle, currentBody.toString());
        return parsed;
    }

    private static void addSection(List<Section> sections, String title, String body) {
        String trimmedBody = body == null ? "" : body.trim();
        if (trimmedBody.isEmpty()) return;
        sections.add(new Section(title, trimmedBody));
    }

    public static class LocalAnswer {
        public final String answer;
        public final String source;

        LocalAnswer(String answer, String source) {
            this.answer = answer;
            this.source = source;
        }
    }

    private static class Section {
        final String title;
        final String body;
        final String normalizedTitle;
        final String normalizedBody;

        Section(String title, String body) {
            this.title = title;
            this.body = body;
            this.normalizedTitle = normalize(title);
            this.normalizedBody = normalize(body);
        }
    }

    private static class ScoredSection {
        final Section section;
        final int score;

        ScoredSection(Section section, int score) {
            this.section = section;
            this.score = score;
        }
    }
}
