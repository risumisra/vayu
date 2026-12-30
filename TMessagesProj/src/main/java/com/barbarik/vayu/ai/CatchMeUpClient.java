package com.barbarik.vayu.ai;

import com.barbarik.vayu.config.VayuConfig;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.Utilities;

import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public final class CatchMeUpClient {

    public interface SummaryCallback {
        void onResult(String summary, String error);
    }

    public static final String SECRET_API_KEY = "ai_api_key";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build();

    private CatchMeUpClient() {
    }

    public static void summarize(List<MessageObject> messages, SummaryCallback callback) {
        String apiKey = KeystoreSecretStore.getSecret(SECRET_API_KEY);
        if (apiKey.isEmpty()) {
            AndroidUtilities.runOnUIThread(() -> callback.onResult(null, "Add your AI API key in Privacy & Power Preferences first."));
            return;
        }
        String endpoint = VayuConfig.getAiEndpointUrl();
        if (endpoint.isEmpty()) {
            AndroidUtilities.runOnUIThread(() -> callback.onResult(null, "Configure an AI endpoint URL in Privacy & Power Preferences."));
            return;
        }

        StringBuilder transcript = new StringBuilder();
        int limit = Math.min(messages.size(), VayuConfig.getAiUnreadFetchLimit());
        for (int i = Math.max(0, messages.size() - limit); i < messages.size(); i++) {
            MessageObject mo = messages.get(i);
            if (mo == null || mo.messageOwner == null || mo.messageOwner.message == null) {
                continue;
            }
            String text = mo.messageOwner.message.trim();
            if (text.isEmpty()) {
                continue;
            }
            transcript.append("- ").append(text).append("\n");
        }

        String prompt = "Summarize these unread chat messages into 4 to 7 concise, factual bullet points. Highlight decisions, questions, and action items.\n\n" + transcript;

        Utilities.globalQueue.postRunnable(() -> {
            try {
                String result = VayuConfig.isAiGeminiMode()
                        ? callGemini(endpoint, apiKey, prompt)
                        : callOpenAiCompatible(endpoint, apiKey, VayuConfig.getAiModel(), prompt);
                AndroidUtilities.runOnUIThread(() -> callback.onResult(result, null));
            } catch (Exception e) {
                AndroidUtilities.runOnUIThread(() -> callback.onResult(null, e.getMessage() == null ? "Request failed" : e.getMessage()));
            }
        });
    }

    private static String callOpenAiCompatible(String endpoint, String apiKey, String model, String prompt) throws Exception {
        JSONObject body = new JSONObject();
        body.put("model", model.isEmpty() ? "gpt-4o-mini" : model);
        JSONArray msgs = new JSONArray();
        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");
        userMsg.put("content", prompt);
        msgs.put(userMsg);
        body.put("messages", msgs);

        Request request = new Request.Builder()
                .url(endpoint)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(body.toString(), JSON))
                .build();

        try (Response response = client.newCall(request).execute()) {
            String raw = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new IllegalStateException("HTTP " + response.code() + ": " + raw);
            }
            JSONObject json = new JSONObject(raw);
            return json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim();
        }
    }

    private static String callGemini(String endpoint, String apiKey, String prompt) throws Exception {
        String url = endpoint.contains("?") ? (endpoint + "&key=" + apiKey) : (endpoint + "?key=" + apiKey);
        JSONObject part = new JSONObject().put("text", prompt);
        JSONObject content = new JSONObject().put("parts", new JSONArray().put(part));
        JSONObject body = new JSONObject().put("contents", new JSONArray().put(content));

        Request request = new Request.Builder()
                .url(url)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(body.toString(), JSON))
                .build();

        try (Response response = client.newCall(request).execute()) {
            String raw = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new IllegalStateException("HTTP " + response.code() + ": " + raw);
            }
            JSONObject json = new JSONObject(raw);
            return json.getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).getString("text").trim();
        }
    }
}
