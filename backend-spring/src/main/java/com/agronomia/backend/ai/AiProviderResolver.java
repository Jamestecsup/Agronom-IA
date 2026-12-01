package com.agronomia.backend.ai;

import com.agronomia.backend.images.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Primary
@Component
public class AiProviderResolver implements AiClient {
    private static final Logger LOG = LoggerFactory.getLogger(AiProviderResolver.class);
    private static final String RED_IMAGE = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAIAAACQkWg2AAAAGElEQVR4nGP4z8BAEiJN9aiGUQ0MQ0kDAJD5/wGaM2eTAAAAAElFTkSuQmCC";
    private static final java.util.regex.Pattern RED = java.util.regex.Pattern.compile("(?iu)^\\s*(?:rojo|red)[.!]?\\s*$");
    private final OpenAiClient system;
    private final ProviderStore store;
    private final ProviderTransport transport;
    private final ObjectMapper json;
    private final int systemQuota;
    private final ConcurrentHashMap<Long, Limits> limits = new ConcurrentHashMap<>();
    private final HttpClient mobileHttp = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String mobileQwenBaseUrl;
    private final String mobileQwenModel;
    private final String mobileQwenApiKey;
    private final String mobileGeminiBaseUrl;
    private final String mobileGeminiModel;
    private final String mobileGeminiApiKey;

    AiProviderResolver(OpenAiClient system, ProviderStore store, ProviderTransport transport, ObjectMapper json,
                       @Value("${AI_SYSTEM_DAILY_QUOTA:25}") int systemQuota,
                       @Value("${ai.mobile.qwen-base-url:}") String mobileQwenBaseUrl,
                       @Value("${ai.mobile.qwen-model:}") String mobileQwenModel,
                       @Value("${ai.mobile.qwen-api-key:}") String mobileQwenApiKey,
                       @Value("${ai.mobile.gemini-base-url:}") String mobileGeminiBaseUrl,
                       @Value("${ai.mobile.gemini-model:}") String mobileGeminiModel,
                       @Value("${ai.mobile.gemini-api-key:}") String mobileGeminiApiKey) {
        if (systemQuota < 1) throw new IllegalArgumentException("AI_SYSTEM_DAILY_QUOTA debe ser positivo.");
        this.system = system;
        this.store = store;
        this.transport = transport;
        this.json = json;
        this.systemQuota = systemQuota;
        this.mobileQwenBaseUrl = mobileQwenBaseUrl;
        this.mobileQwenModel = mobileQwenModel;
        this.mobileQwenApiKey = mobileQwenApiKey;
        this.mobileGeminiBaseUrl = mobileGeminiBaseUrl;
        this.mobileGeminiModel = mobileGeminiModel;
        this.mobileGeminiApiKey = mobileGeminiApiKey;
    }

    @Override public String reply(String step, List<Map<String, Object>> messages, boolean vision) {
        return system.reply(step, messages, vision);
    }

    @Override public JsonNode json(String step, List<Map<String, Object>> messages, boolean vision) {
        return system.json(step, messages, vision);
    }

    @Override public AiClient forUser(long owner) {
        if (MobileAiContext.isMobile()) {
            return new MobileFixedClient(owner);
        }
        var profile = store.active(owner);
        return profile == null ? new SystemClient(owner) : new CustomClient(profile);
    }

    ProviderStore.Profile probe(long owner, String id) {
        var profile = store.require(owner, id);
        var limiter = acquire(owner, profile.concurrency(), true);
        try {
            long started = System.nanoTime();
            var deadline = Deadline.after(Duration.ofSeconds(28));
            var plain = perform(profile, List.of(AiClient.message("user", "Responde OK.")), false, deadline.cap(Duration.ofSeconds(8)));
            if (content(plain).isBlank()) {
                return store.recordProbe(profile, false, false, false, profile.context(), latency(started));
            }
            var structured = perform(profile, List.of(AiClient.message("user", "Responde con el JSON {\"ok\":true}.")),
                    true, deadline.cap(Duration.ofSeconds(6)));
            boolean jsonMode = parseObject(content(structured)).path("ok").asBoolean(false);
            var image = Map.<String, Object>of("role", "user", "content", List.of(
                    Map.of("type", "text", "text", "¿Cuál es el color sólido de la imagen? Responde solo con el nombre del color."),
                    Map.of("type", "image_url", "image_url", Map.of("url", RED_IMAGE))));
            var visual = perform(profile, List.of(image), false, deadline.cap(Duration.ofSeconds(7)));
            boolean vision = visual.status() == 200 && RED.matcher(content(visual)).matches();
            int context = profile.context();
            if (deadline.remainingNanos() > 2_000_000_000L) {
                var models = transport.call(profile, "/models", null, deadline.cap(Duration.ofSeconds(4)));
                for (var model : models.body().path("data")) {
                    if (!profile.model().equals(model.path("id").asText())) continue;
                    int reported = model.path("context_length").asInt(model.path("context_window").asInt(0));
                    if (reported >= 1024 && reported <= 262144) context = Math.min(context, reported);
                }
            }
            return store.recordProbe(profile, true, vision, jsonMode, context, latency(started));
        } finally {
            limiter.end();
        }
    }

    private static long latency(long started) { return (System.nanoTime() - started) / 1_000_000; }

    private ProviderTransport.Response perform(ProviderStore.Profile profile, List<Map<String, Object>> messages,
                                               boolean jsonMode, Deadline deadline) {
        var body = json.createObjectNode().put("model", profile.model()).put("max_tokens", profile.output());
        body.set("messages", json.valueToTree(messages));
        if (jsonMode) body.putObject("response_format").put("type", "json_object");
        return transport.call(profile, "/chat/completions", body, deadline);
    }

    private static String content(ProviderTransport.Response response) {
        return response.body().path("choices").path(0).path("message").path("content").asText("");
    }

    private JsonNode parseObject(String text) {
        int first = text.indexOf('{'), last = text.lastIndexOf('}');
        if (first >= 0 && last > first) {
            try { return json.readTree(text.substring(first, last + 1)); }
            catch (java.io.IOException ignored) {}
        }
        return json.missingNode();
    }

    private final class SystemClient implements AiClient {
        private final long owner;
        private SystemClient(long owner) { this.owner = owner; }

        @Override public String reply(String step, List<Map<String, Object>> messages, boolean vision) {
            return system.withCharge(() -> store.useSystem(owner, systemQuota), () -> system.reply(step, messages, vision));
        }
        @Override public JsonNode json(String step, List<Map<String, Object>> messages, boolean vision) {
            return system.withCharge(() -> store.useSystem(owner, systemQuota), () -> system.json(step, messages, vision));
        }
        @Override public JsonResponse jsonWithin(String step, List<Map<String, Object>> messages, boolean vision, Deadline deadline, boolean retry) {
            return system.withCharge(() -> store.useSystem(owner, systemQuota),
                    () -> system.jsonWithin(step, messages, vision, deadline, retry));
        }
        @Override public JsonResponse auxiliaryJsonWithin(String step, List<Map<String, Object>> messages, Deadline deadline, boolean retry) {
            return system.withCharge(() -> store.useSystem(owner, systemQuota),
                    () -> system.auxiliaryJsonWithin(step, messages, deadline, retry));
        }
    }

    private final class CustomClient implements AiClient {
        private final ProviderStore.Profile profile;
        private volatile double tokenAdjustment = 1;
        private CustomClient(ProviderStore.Profile profile) { this.profile = profile; }

        @Override public int concurrency() { return profile.concurrency(); }
        @Override public boolean supportsVision() { return profile.vision(); }
        @Override public int inputBudget() { return profile.context() - profile.output(); }
        @Override public int outputBudget() { return profile.output(); }
        @Override public int estimateCharacters(int characters) { return (int) Math.ceil(characters / 3.0 * 1.2 * tokenAdjustment); }

        @Override public String reply(String step, List<Map<String, Object>> messages, boolean vision) {
            return request(messages, vision, false, Deadline.after(Duration.ofSeconds(45)));
        }

        @Override public JsonNode json(String step, List<Map<String, Object>> messages, boolean vision) {
            return jsonWithin(step, messages, vision, Deadline.after(Duration.ofSeconds(45)), false).value();
        }

        @Override public JsonResponse jsonWithin(String step, List<Map<String, Object>> messages, boolean vision,
                                                Deadline deadline, boolean retry) {
            String result = request(messages, vision, true, deadline);
            JsonNode value = parseObject(result);
            if (!value.isObject()) throw new Failure("El modelo no devolvió un objeto JSON válido.", false);
            return new JsonResponse(value, result.length());
        }

        private String request(List<Map<String, Object>> messages, boolean vision, boolean structured, Deadline deadline) {
            var active = store.active(profile.owner());
            if (active == null || !active.id().equals(profile.id())
                    || !java.util.Arrays.equals(active.secret().nonce(), profile.secret().nonce())) {
                throw new ApiException(HttpStatus.CONFLICT, "El proveedor activo cambió. Vuelve a iniciar la operación.");
            }
            if (vision && !profile.vision()) throw new Failure("Este modelo no admite imágenes.", true);
            int estimate = estimate(messages);
            if (estimate > inputBudget()) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "El contenido no cabe en el contexto del modelo activo.");
            var limiter = acquire(profile.owner(), profile.concurrency(), false);
            try {
                var response = perform(active, messages, structured, deadline.cap(Duration.ofSeconds(75)));
                int actual = response.body().path("usage").path("prompt_tokens").asInt(0);
                if (actual > estimate) tokenAdjustment = Math.min(4, Math.max(tokenAdjustment, (double)actual / estimate));
                String value = content(response);
                if (response.status() == 429) throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "El proveedor alcanzó su límite de solicitudes.");
                if (value.isBlank()) throw new Failure("El proveedor no devolvió contenido utilizable.", false);
                return value;
            } finally {
                limiter.end();
            }
        }
    }

    private final class MobileFixedClient implements AiClient {
        private final long owner;
        private volatile double tokenAdjustment = 1;

        MobileFixedClient(long owner) {
            this.owner = owner;
        }

        @Override public int concurrency() { return 2; }
        @Override public boolean supportsVision() { return true; }
        @Override public int inputBudget() { return 120000; }
        @Override public int outputBudget() { return 2048; }
        @Override public int estimateCharacters(int characters) { return (int) Math.ceil(characters / 3.0 * 1.2 * tokenAdjustment); }

        @Override public String reply(String step, List<Map<String, Object>> messages, boolean vision) {
            String prompt = flattenForSimple(messages);
            return callMobile(prompt, false, Deadline.after(Duration.ofSeconds(45)));
        }

        @Override public JsonNode json(String step, List<Map<String, Object>> messages, boolean vision) {
            return jsonWithin(step, messages, vision, Deadline.after(Duration.ofSeconds(45)), false).value();
        }

        @Override public JsonResponse jsonWithin(String step, List<Map<String, Object>> messages, boolean vision,
                                                Deadline deadline, boolean retry) {
            String prompt = flattenForSimple(messages);
            String result = callMobile(prompt, true, deadline);
            JsonNode value = parseObject(result);
            if (!value.isObject()) throw new Failure("El modelo no devolvió un objeto JSON válido.", false);
            return new JsonResponse(value, result.length());
        }

        @Override public JsonResponse auxiliaryJsonWithin(String step, List<Map<String, Object>> messages, Deadline deadline, boolean retry) {
            return jsonWithin(step, messages, false, deadline, retry);
        }

        private String callMobile(String userContent, boolean asJson, Deadline deadline) {
            String qwenErr = null;
            try {
                return callQwen(userContent, asJson, deadline);
            } catch (Exception e) {
                qwenErr = e.getMessage();
                LOG.warn("Móvil IA: fallo Qwen, usando respaldo Gemini: {}", qwenErr);
            }
            String geminiErr = null;
            try {
                return callGeminiOpenAi(userContent, asJson, deadline);
            } catch (Exception e) {
                geminiErr = e.getMessage();
                LOG.warn("Móvil IA: fallo Gemini: {}", geminiErr);
                throw new Failure("Qwen: " + (qwenErr == null ? "sin detalle" : qwenErr) + " | Gemini: " + geminiErr, false);
            }
        }

        private String callQwen(String userContent, boolean asJson, Deadline deadline) {
            if (mobileQwenBaseUrl == null || mobileQwenBaseUrl.isBlank() || mobileQwenApiKey == null || mobileQwenApiKey.isBlank()) {
                throw new RuntimeException("Qwen no configurado");
            }
            var body = json.createObjectNode()
                    .put("model", mobileQwenModel)
                    .put("temperature", asJson ? 0.1 : 0.2);
            var msgs = json.createArrayNode();
            var m = msgs.addObject();
            m.put("role", "user");
            m.put("content", userContent);
            body.set("messages", msgs);
            if (asJson) body.putObject("response_format").put("type", "json_object");
            String url = mobileQwenBaseUrl.replaceFirst("/+$", "") + "/v1/chat/completions";
            var req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(80))
                    .header("Authorization", "Bearer " + mobileQwenApiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();
            try {
                var resp = mobileHttp.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                    throw new RuntimeException("Qwen HTTP " + resp.statusCode());
                }
                JsonNode j = json.readTree(resp.body());
                String content = j.path("choices").path(0).path("message").path("content").asText("");
                if (content.isBlank()) throw new RuntimeException("Qwen respuesta vacía");
                return content;
            } catch (IOException e) {
                throw new RuntimeException("Qwen IO: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Qwen interrumpido");
            }
        }

        private String callGeminiOpenAi(String userContent, boolean asJson, Deadline deadline) {
            if (mobileGeminiApiKey == null || mobileGeminiApiKey.isBlank()) {
                throw new RuntimeException("Gemini respaldo no configurado");
            }
            String model = (mobileGeminiModel == null || mobileGeminiModel.isBlank()) ? "gemini-3.5-flash-lite" : mobileGeminiModel;
            var body = json.createObjectNode();
            var contents = json.createArrayNode();
            var c = contents.addObject();
            c.put("role", "user");
            var parts = json.createArrayNode();
            var p = parts.addObject();
            p.put("text", userContent == null ? "" : userContent);
            c.set("parts", parts);
            body.set("contents", contents);
            if (asJson) {
                var gen = body.putObject("generationConfig");
                gen.put("responseMimeType", "application/json");
            }
            String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + mobileGeminiApiKey;
            var req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(80))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();
            try {
                var resp = mobileHttp.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                    throw new RuntimeException("Gemini HTTP " + resp.statusCode() + ": " + resp.body());
                }
                JsonNode j = json.readTree(resp.body());
                String content = j.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
                if (content.isBlank()) throw new RuntimeException("Gemini respuesta vacía");
                return content;
            } catch (IOException e) {
                throw new RuntimeException("Gemini IO: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Gemini interrumpido");
            }
        }

        private String flattenForSimple(List<Map<String, Object>> messages) {
            StringBuilder sb = new StringBuilder();
            for (Map<String, Object> msg : messages) {
                Object c = msg.get("content");
                if (c instanceof String s) {
                    sb.append(s).append("\n\n");
                } else if (c instanceof List<?> parts) {
                    for (Object p : parts) {
                        if (p instanceof Map<?,?> pm) {
                            Object t = pm.get("text");
                            if (t != null) sb.append(t).append("\n");
                        }
                    }
                    sb.append("\n");
                } else if (c != null) {
                    sb.append(c.toString()).append("\n\n");
                }
            }
            String out = sb.toString().strip();
            return out.isBlank() ? "Responde brevemente." : out;
        }
    }

    private Limits acquire(long owner, int maximum, boolean probe) {
        return limits.compute(owner, (id, current) -> {
            var limiter = current == null ? new Limits() : current;
            limiter.begin(maximum, probe);
            return limiter;
        });
    }

    @Scheduled(fixedDelay = 300_000)
    void removeExpiredLimits() {
        long hour = System.currentTimeMillis() / 3_600_000;
        limits.forEach((owner, ignored) -> limits.computeIfPresent(owner,
                (id, limiter) -> limiter.expiredBefore(hour) ? null : limiter));
    }

    private static final class Limits {
        private long minute = -1, hour = -1;
        private int generation, probes, concurrent;
        synchronized void begin(int maximum, boolean probe) {
            long time = System.currentTimeMillis();
            if (time / 60_000 != minute) { minute = time / 60_000; generation = 0; }
            if (time / 3_600_000 != hour) { hour = time / 3_600_000; probes = 0; }
            if (concurrent >= maximum || (probe ? probes >= 10 : generation >= 60)) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Se alcanzó el límite de solicitudes de IA.");
            }
            if (probe) probes++; else generation++;
            concurrent++;
        }
        synchronized void end() { concurrent--; }
        synchronized boolean expiredBefore(long currentHour) { return concurrent == 0 && hour < currentHour; }
    }
}
