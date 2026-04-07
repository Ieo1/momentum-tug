package com.example.momentumtug.utility.Assistant;

import org.json.JSONObject;
import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class AssistantProxyClient {
    private static final int TIMEOUT_MS = 10000;

    private final String endpointUrl;

    public AssistantProxyClient(String endpointUrl) {
        this.endpointUrl = endpointUrl == null ? "" : endpointUrl.trim();
    }

    public boolean isConfigured() {
        return !endpointUrl.isEmpty();
    }

    public OnlineAnswer ask(String question, String context, String appVersion, List<Message> history) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException("Assistant proxy URL is not configured.");
        }

        JSONObject payload = new JSONObject();
        payload.put("question", question);
        payload.put("context", context);
        payload.put("appVersion", appVersion);
        payload.put("history", buildHistoryPayload(history));

        HttpURLConnection connection = null;
        try {
            URL url = new URL(endpointUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "application/json");

            byte[] payloadBytes = payload.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(payloadBytes);
            }

            int status = connection.getResponseCode();
            String responseBody = readBody(status >= 200 && status < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream());

            if (status < 200 || status >= 300) {
                throw new IOException("Assistant proxy returned HTTP " + status);
            }

            JSONObject response = new JSONObject(responseBody);
            String answer = response.optString("answer", "").trim();
            if (answer.isEmpty()) {
                throw new IOException("Assistant proxy returned an empty answer.");
            }
            return new OnlineAnswer(answer, response.optString("source", "online"));
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String readBody(InputStream inputStream) throws IOException {
        if (inputStream == null) return "";
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        }
        return builder.toString();
    }

    private static JSONArray buildHistoryPayload(List<Message> history) throws Exception {
        JSONArray array = new JSONArray();
        if (history == null) return array;

        for (Message message : history) {
            if (message == null || message.role == null || message.content == null) continue;
            String role = message.role.trim();
            String content = message.content.trim();
            if (role.isEmpty() || content.isEmpty()) continue;

            JSONObject item = new JSONObject();
            item.put("role", role);
            item.put("content", content);
            array.put(item);
        }
        return array;
    }

    public static class Message {
        public final String role;
        public final String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    public static class OnlineAnswer {
        public final String answer;
        public final String source;

        OnlineAnswer(String answer, String source) {
            this.answer = answer;
            this.source = source;
        }
    }
}
