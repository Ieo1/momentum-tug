package com.example.momentumtug.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import com.example.momentumtug.BuildConfig;
import com.example.momentumtug.R;
import com.example.momentumtug.utility.Assistant.AssistantKnowledgeBase;
import com.example.momentumtug.utility.Assistant.AssistantProxyClient;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HelpAssistantActivity extends AppCompatActivity {
    public static final String EXTRA_INITIAL_QUESTION = "com.example.momentumtug.EXTRA_INITIAL_QUESTION";

    private static final String STATE_HISTORY = "assistant_history";
    private static final String STATE_ONLINE_HISTORY_ROLES = "assistant_online_history_roles";
    private static final String STATE_ONLINE_HISTORY_CONTENTS = "assistant_online_history_contents";
    private static final int MAX_REQUEST_HISTORY_MESSAGES = 4;
    private static final int MAX_STORED_HISTORY_MESSAGES = 8;

    private TextView tvHistory;
    private TextView tvStatus;
    private EditText editQuestion;
    private Button btnSend;
    private ScrollView scrollHistory;

    private final StringBuilder history = new StringBuilder();
    private final ArrayList<AssistantProxyClient.Message> conversationHistory = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private ExecutorService executorService;

    private AssistantKnowledgeBase knowledgeBase;
    private AssistantProxyClient proxyClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.hide();
        }
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        setContentView(R.layout.activity_help_assistant);
        bindViews();

        executorService = Executors.newSingleThreadExecutor();
        proxyClient = new AssistantProxyClient(BuildConfig.ASSISTANT_PROXY_URL);

        try {
            knowledgeBase = AssistantKnowledgeBase.load(this);
        } catch (IOException e) {
            appendAssistantMessage("Não foi possível carregar o material de instruções do app.", "local");
            setInputEnabled(false);
        }

        btnSend.setOnClickListener(v -> submitCurrentQuestion());
        findViewById(R.id.btn_assistant_back).setOnClickListener(v -> finish());
        editQuestion.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                submitCurrentQuestion();
                return true;
            }
            return false;
        });

        if (savedInstanceState != null) {
            history.append(savedInstanceState.getString(STATE_HISTORY, ""));
            restoreConversationHistory(savedInstanceState);
            tvHistory.setText(history.toString());
            updateIdleStatus();
        } else {
            appendAssistantMessage("Olá! Posso responder dúvidas sobre o uso do Momentum TUG, o procedimento do teste, sensores, resultados, filtros e exportação.", "local");
            String initialQuestion = getIntent().getStringExtra(EXTRA_INITIAL_QUESTION);
            if (initialQuestion != null && !initialQuestion.trim().isEmpty()) {
                askQuestion(initialQuestion.trim());
            } else {
                updateIdleStatus();
            }
        }
    }

    private void bindViews() {
        tvHistory = findViewById(R.id.tv_assistant_history);
        tvStatus = findViewById(R.id.tv_assistant_status);
        editQuestion = findViewById(R.id.edit_assistant_question);
        btnSend = findViewById(R.id.btn_assistant_send);
        scrollHistory = findViewById(R.id.scroll_assistant_history);
    }

    private void submitCurrentQuestion() {
        String question = editQuestion.getText().toString().trim();
        if (question.isEmpty()) {
            return;
        }
        editQuestion.setText("");
        askQuestion(question);
    }

    private void askQuestion(String question) {
        if (knowledgeBase == null) {
            appendAssistantMessage("O material de instruções não está disponível no momento.", "local");
            return;
        }

        appendUserMessage(question);

        AssistantKnowledgeBase.LocalAnswer localAnswer = knowledgeBase.answerLocally(question);
        String context = knowledgeBase.buildRelevantContext(question);
        List<AssistantProxyClient.Message> requestHistory = getRecentConversationHistory();
        if (context.isEmpty() && !requestHistory.isEmpty()) {
            context = knowledgeBase.buildRelevantContext(question + " " + buildHistorySearchText(requestHistory));
        }

        if ("guardrail".equals(localAnswer.source) || context.isEmpty()) {
            appendAssistantMessage(localAnswer.answer, localAnswer.source);
            recordExchange(question, localAnswer.answer);
            updateIdleStatus();
            return;
        }

        if (!proxyClient.isConfigured()) {
            appendAssistantMessage(localAnswer.answer, "local");
            recordExchange(question, localAnswer.answer);
            updateIdleStatus();
            return;
        }

        final String requestContext = context;
        setInputEnabled(false);
        tvStatus.setText("Consultando assistente online...");
        executorService.execute(() -> {
            try {
                AssistantProxyClient.OnlineAnswer onlineAnswer = proxyClient.ask(
                        question,
                        requestContext,
                        BuildConfig.VERSION_NAME,
                        requestHistory);
                mainHandler.post(() -> {
                    appendAssistantMessage(onlineAnswer.answer, onlineAnswer.source);
                    recordExchange(question, onlineAnswer.answer);
                    setInputEnabled(true);
                    updateIdleStatus();
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    String fallbackAnswer = localAnswer.answer + "\n\n(Resposta local usada porque o assistente online não respondeu.)";
                    appendAssistantMessage(fallbackAnswer, "local");
                    recordExchange(question, localAnswer.answer);
                    setInputEnabled(true);
                    updateIdleStatus();
                });
            }
        });
    }

    private void appendUserMessage(String message) {
        appendToHistory("Você:\n" + message + "\n\n");
    }

    private void appendAssistantMessage(String message, String source) {
        String label = "Assistente";
        if ("online".equals(source)) {
            label += " (online)";
        } else if ("guardrail".equals(source)) {
            label += " (segurança)";
        } else {
            label += " (local)";
        }
        appendToHistory(label + ":\n" + message + "\n\n");
    }

    private void appendToHistory(String message) {
        history.append(message);
        tvHistory.setText(history.toString());
        scrollHistory.post(() -> scrollHistory.fullScroll(View.FOCUS_DOWN));
    }

    private void updateIdleStatus() {
        if (proxyClient != null && proxyClient.isConfigured()) {
            tvStatus.setText("Modo híbrido: tentando resposta online com fallback local.");
        } else {
            tvStatus.setText("Modo local: configure ASSISTANT_PROXY_URL para ativar o proxy online.");
        }
    }

    private void setInputEnabled(boolean enabled) {
        editQuestion.setEnabled(enabled);
        btnSend.setEnabled(enabled);
    }

    private List<AssistantProxyClient.Message> getRecentConversationHistory() {
        int fromIndex = Math.max(0, conversationHistory.size() - MAX_REQUEST_HISTORY_MESSAGES);
        return new ArrayList<>(conversationHistory.subList(fromIndex, conversationHistory.size()));
    }

    private String buildHistorySearchText(List<AssistantProxyClient.Message> messages) {
        StringBuilder searchText = new StringBuilder();
        for (AssistantProxyClient.Message message : messages) {
            if (message != null && message.content != null) {
                searchText.append(' ').append(message.content);
            }
        }
        return searchText.toString();
    }

    private void recordExchange(String userQuestion, String assistantAnswer) {
        conversationHistory.add(new AssistantProxyClient.Message("user", userQuestion));
        conversationHistory.add(new AssistantProxyClient.Message("assistant", assistantAnswer));
        while (conversationHistory.size() > MAX_STORED_HISTORY_MESSAGES) {
            conversationHistory.remove(0);
        }
    }

    private void restoreConversationHistory(Bundle savedInstanceState) {
        ArrayList<String> roles = savedInstanceState.getStringArrayList(STATE_ONLINE_HISTORY_ROLES);
        ArrayList<String> contents = savedInstanceState.getStringArrayList(STATE_ONLINE_HISTORY_CONTENTS);
        if (roles == null || contents == null) return;

        int count = Math.min(roles.size(), contents.size());
        for (int i = 0; i < count; i++) {
            conversationHistory.add(new AssistantProxyClient.Message(roles.get(i), contents.get(i)));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_HISTORY, history.toString());
        ArrayList<String> roles = new ArrayList<>();
        ArrayList<String> contents = new ArrayList<>();
        for (AssistantProxyClient.Message message : conversationHistory) {
            roles.add(message.role);
            contents.add(message.content);
        }
        outState.putStringArrayList(STATE_ONLINE_HISTORY_ROLES, roles);
        outState.putStringArrayList(STATE_ONLINE_HISTORY_CONTENTS, contents);
    }

    @Override
    protected void onDestroy() {
        if (executorService != null) {
            executorService.shutdownNow();
        }
        super.onDestroy();
    }
}
