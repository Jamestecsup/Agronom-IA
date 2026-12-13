package com.agronomia.backend.user;

import com.agronomia.backend.ai.AiClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

@Service
public class PlantCards {
    private static final Logger LOG = LoggerFactory.getLogger(PlantCards.class);
    private static final Duration MIN_OPTIONAL = Duration.ofSeconds(5);
    private static final int ENRICHMENT_SECONDS = 75;
    private static final int CANDIDATE_SECONDS = 45;
    private static final int CANDIDATE_OUTPUT_TOKENS = 200;
    private static final int MAX_CANDIDATES_PER_REQUEST = 4;
    private static final Map<String, String> ALIASES = Map.of(
            "descripcion", "description", "luz", "light", "riego", "watering", "suelo", "soil",
            "clima", "climate", "floracion", "flowering", "usos", "uses", "cuidados", "care");
    private static final List<String> KEYS = List.of(
            "description", "light", "watering", "soil", "climate", "flowering", "uses", "care");
    private static final List<String> TITLES = List.of(
            "Descripción", "Luz", "Riego", "Suelo", "Clima", "Floración", "Usos", "Cuidados");
    private static final Set<String> MATERIAL_KEYS = Set.of("light", "watering", "soil", "climate", "care");
    private static final Set<String> UNKNOWN = Set.of("unknown", "desconocido", "desconocida",
            "no disponible", "n/a", "no se conoce", "sin informacion", "sin información", "no sé", "no se");
    private static final String FALLBACK = "No hay información fiable para esta categoría.";
    private static final String CONDITIONS = " El cuidado puede variar según el clima y la variedad.";
    public static final String INSUFFICIENT = "Identificamos la especie, pero no encontramos información suficiente sobre sus cuidados.";

    private final ObjectMapper mapper;
    private final AiClient ai;
    private final boolean candidateHints;
    private final SensitivePlantClaims sensitiveClaims;
    private final ExecutorService enrichment = Executors.newFixedThreadPool(4);

    public PlantCards(ObjectMapper mapper, AiClient ai,
                      @Value("${AI_CANDIDATE_HINTS:true}") boolean candidateHints,
                      @Value("${AI_SENSITIVE_TERMS:}") String additionalSensitiveTerms) {
        this.mapper = mapper;
        this.ai = ai;
        this.candidateHints = candidateHints;
        this.sensitiveClaims = new SensitivePlantClaims(additionalSensitiveTerms);
    }

    @jakarta.annotation.PreDestroy
    void stop() { enrichment.shutdownNow(); }

    public List<JsonNode> ranked(JsonNode raw) {
        var results = new ArrayList<JsonNode>();
        raw.path("results").forEach(results::add);
        results.sort(Comparator.comparingDouble((JsonNode row) -> row.path("score").asDouble()).reversed());
        return results;
    }

    public ObjectNode header(JsonNode row) {
        JsonNode species = row.path("species");
        return mapper.createObjectNode()
                .put("common_name", species.path("commonNames").path(0).asText(""))
                .put("scientific_name", scientific(row))
                .put("authorship", species.path("scientificNameAuthorship").asText(""))
                .put("family", species.path("family").path("scientificNameWithoutAuthor").asText(""))
                .put("confidence", row.path("score").asDouble());
    }

    public String scientific(JsonNode row) {
        JsonNode species = row.path("species");
        return species.path("scientificNameWithoutAuthor").asText(species.path("scientificName").asText(""));
    }

    public ArrayNode candidates(List<JsonNode> rows, boolean hints, AiClient.Deadline deadline) {
        return candidates(rows, hints, deadline, ai);
    }

    ArrayNode candidates(List<JsonNode> rows, boolean hints, AiClient.Deadline deadline, AiClient client) {
        ArrayNode output = mapper.createArrayNode();
        for (JsonNode row : rows) {
            ObjectNode item = header(row);
            item.remove(List.of("common_name", "authorship"));
            item.set("common_names", array(row.path("species").path("commonNames")));
            if (hints) {
                item.put("hint", "");
                item.putArray("terms");
            }
            output.add(item);
        }
        if (!hints || !candidateHints || output.isEmpty()) return output;
        String system = skill("candidate-hints") + """
                Devuelve un objeto con una clave por nombre científico y valores
                {"hint":"pista visual","terms":[{"word":"término","meaning":"definición"}]}.
                """;
        int batchSize = Math.max(1, Math.min(MAX_CANDIDATES_PER_REQUEST,
                client.outputBudget() / CANDIDATE_OUTPUT_TOKENS));
        var jobs = new ArrayList<java.util.function.Supplier<JsonNode>>();
        for (int start = 0; start < output.size(); start += batchSize) {
            ArrayNode group = mapper.createArrayNode();
            for (int index = start; index < Math.min(output.size(), start + batchSize); index++) {
                group.add(output.get(index).deepCopy());
            }
            String input = group.toString();
            jobs.add(() -> optional(client, "candidate-hints", system, input, deadline, CANDIDATE_SECONDS, false));
        }
        Map<String, JsonNode> details = new LinkedHashMap<>();
        try {
            batches(jobs, client.concurrency(), result -> result.fields().forEachRemaining(
                    entry -> details.put(entry.getKey(), entry.getValue())));
        } catch (RuntimeException error) {
            // Las pistas son opcionales: un lote caído no debe tumbar las candidatas.
            LOG.info("IA paso=candidate-hints omitido motivo={}", error.getClass().getSimpleName());
        }
        for (JsonNode candidate : output) {
            ObjectNode item = (ObjectNode) candidate;
            JsonNode found = details.getOrDefault(item.path("scientific_name").asText(), mapper.missingNode());
            item.put("hint", limit(clean(found.path("hint")), 800));
            item.set("terms", sanitized(found.path("terms"), "word", "meaning", 80, 300, 6));
        }
        long described = java.util.stream.StreamSupport.stream(output.spliterator(), false)
                .filter(candidate -> !candidate.path("hint").asText().isBlank()).count();
        LOG.info("IA paso=candidate-hints candidatos={} descritos={} lote={}", output.size(), described, batchSize);
        return output;
    }

    public ObjectNode generate(JsonNode species, AiClient.Deadline deadline) {
        return generate(species, deadline, ai);
    }

    AiClient client(long user) { return ai.forUser(user); }
    boolean hasCandidateHints() { return candidateHints; }

    ObjectNode generate(JsonNode species, AiClient.Deadline deadline, AiClient client) {
        ObjectNode plant = header(species);
        String fact = "Ficha de Pl@ntNet:\n" + plant + "\nReferencias taxonómicas:\n" + species.path("species");
        String refined = client.inputBudget() < 2000 ? "" :
                optional(client, "refine", skill("refine-prompt"), fact, deadline, 25, true).path("prompt").asText("");
        String categoryRules = KEYS.stream().map(key -> "### " + key + "\n" + skill("categories/" + key))
                .collect(Collectors.joining("\n"));
        ObjectNode shape = mapper.createObjectNode();
        KEYS.forEach(key -> shape.put(key, "texto de la categoría"));
        String system = """
                Genera una ficha botánica en español. Lee las instrucciones de contenido para las ocho categorías.
                Usa español común, sin anglicismos ni palabras inventadas. Habla solo de la especie identificada.
                Omite afirmaciones medicinales, curativas, de toxicidad, de comestibilidad o de consumo seguro.
                """ + categoryRules + """

                Devuelve un objeto JSON con las ocho claves obligatorias del ejemplo, cada una con un texto
                de 4 a 6 frases. Da la mejor guía general con rangos y condiciones. Escribe "unknown" solo
                si no conoces la especie. Ejemplo de forma obligatoria:
                """ + shape;
        String input = fact + "\n" + refined;
        AiClient.Deadline categoryDeadline = deadline.cap(Duration.ofSeconds(90));
        boolean small = !fits(client, system, input) || client.outputBudget() < KEYS.size() * 100;
        ObjectNode received = small ? smallCategories(client, plant, categoryDeadline)
                : categories(client, system, input, categoryDeadline, true);
        if (received.size() <= 4) {
            if (categoryDeadline.remainingNanos() < MIN_OPTIONAL.toNanos()) throw new NoPlantInformation();
            try {
                received = small ? smallCategories(client, plant, categoryDeadline) : categories(client, system + """

                        Corrección obligatoria: escribe siempre la mejor guía general con sus condiciones.
                        Usa "unknown" solo si no conoces la especie. Completa las ocho claves en un único JSON.
                        """, input, categoryDeadline, false);
            } catch (AiClient.Failure error) {
                throw new NoPlantInformation();
            }
            if (received.size() <= 4) throw new NoPlantInformation();
        }
        ObjectNode texts = mapper.createObjectNode();
        Set<String> affected = new TreeSet<>();
        int removed = 0;
        for (String key : KEYS) {
            var filtered = sensitiveClaims.filter(received.path(key).asText(""));
            if (!filtered.text().isBlank()) texts.put(key, filtered.text());
            if (filtered.removed() > 0) affected.add(key);
            removed += filtered.removed();
        }
        LOG.info("Ficha IA oraciones_filtradas={}", removed);
        Enrichment enrichment = enrichments(client, plant.path("scientific_name").asText(), texts, deadline, true);
        JsonNode g = enrichment.glossary();
        JsonNode m = enrichment.materials();
        ArrayNode sections = plant.putArray("sections");
        for (int i = 0; i < KEYS.size(); i++) {
            String key = KEYS.get(i);
            String body = texts.path(key).asText(FALLBACK) + CONDITIONS;
            if (affected.contains(key)) body += " " + SensitivePlantClaims.NOTICE;
            ObjectNode section = sections.addObject().put("key", key).put("title", TITLES.get(i))
                    .put("body", body);
            section.set("terms", array(g.path(key)));
            section.set("materials", array(m.path(key)));
        }
        return plant;
    }

    public String skill(String id) {
        try {
            return new ClassPathResource("skills/" + id + ".md", PlantCards.class.getClassLoader())
                    .getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException error) {
            throw new IllegalStateException("Falta una instrucción de IA en el paquete.", error);
        }
    }

    private AiClient.JsonResponse ask(AiClient client, String step, String system, String user,
                                      AiClient.Deadline deadline, boolean retry) {
        return client.jsonWithin(step, List.of(AiClient.message("system", system), AiClient.message("user", user)),
                false, deadline, retry);
    }

    private ObjectNode categories(AiClient client, String system, String input, AiClient.Deadline deadline, boolean retry) {
        AiClient.JsonResponse response = ask(client, "categories", system, input, deadline, retry);
        Map<String, JsonNode> values = new LinkedHashMap<>();
        response.value().fields().forEachRemaining(entry -> {
            String name = Normalizer.normalize(entry.getKey().strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "");
            String key = ALIASES.getOrDefault(name, name);
            if (KEYS.contains(key)) values.merge(key, entry.getValue(),
                    (first, second) -> flatten(first).isBlank() ? second : first);
        });
        Set<String> missing = new TreeSet<>(KEYS);
        missing.removeAll(values.keySet());
        Set<String> unknown = new TreeSet<>();
        Set<String> nonTextual = new TreeSet<>();
        ObjectNode result = mapper.createObjectNode();
        values.forEach((key, value) -> {
            if (!value.isTextual()) nonTextual.add(key);
            if (isUnknown(value)) unknown.add(key);
            String text = flatten(value);
            if (!text.isBlank()) result.put(key, text);
        });
        LOG.info("IA categories caracteres={} claves_faltantes={} claves_unknown={} claves_no_textuales={}",
                response.characters(), missing, unknown, nonTextual);
        return result;
    }

    private JsonNode optional(AiClient client, String step, String system, String user, AiClient.Deadline deadline,
                              int seconds, boolean retry) {
        AiClient.Deadline allowance = optionalDeadline(step, deadline, seconds);
        if (allowance == null) return mapper.missingNode();
        if (!fits(client, system, user)) {
            LOG.info("IA paso={} opcional_omitido motivo=contexto_insuficiente", step);
            return mapper.missingNode();
        }
        try {
            return ask(client, step, system, user, allowance, retry).value();
        } catch (AiClient.Failure error) {
            LOG.info("IA paso={} opcional_fallo tipo={}", step, error.getClass().getSimpleName());
            return mapper.missingNode();
        }
    }

    private AiClient.Deadline optionalDeadline(String step, AiClient.Deadline deadline, int seconds) {
        long remaining = deadline.remainingNanos();
        if (remaining < MIN_OPTIONAL.toNanos()) {
            LOG.info("IA paso={} opcional_omitido restante_ms={}", step, TimeUnit.NANOSECONDS.toMillis(remaining));
            return null;
        }
        AiClient.Deadline allowance = deadline.cap(Duration.ofSeconds(seconds));
        LOG.info("IA paso={} opcional_inicio restante_ms={} plazo_ms={}", step,
                TimeUnit.NANOSECONDS.toMillis(remaining), TimeUnit.NANOSECONDS.toMillis(allowance.remainingNanos()));
        return allowance;
    }

    Enrichment enrichments(String species, ObjectNode texts, AiClient.Deadline deadline, boolean retry) {
        return enrichments(ai, species, texts, deadline, retry);
    }

    private Enrichment enrichments(AiClient client, String species, ObjectNode texts, AiClient.Deadline deadline, boolean retry) {
        ObjectNode materialTexts = mapper.createObjectNode();
        for (String key : KEYS) {
            if (MATERIAL_KEYS.contains(key) && texts.has(key)) materialTexts.set(key, texts.get(key));
        }
        var glossary = enrich(client, "glossary", "terms", "word", "meaning",
                80, 160, 5, species, texts, deadline, retry);
        if (client.inputBudget() != Integer.MAX_VALUE) await(glossary);
        var materials = enrich(client, "materials", "items", "name", "detail",
                100, 180, 4, species, materialTexts, deadline, retry);
        return new Enrichment(await(glossary), await(materials));
    }

    record Enrichment(JsonNode glossary, JsonNode materials) {}

    private CompletableFuture<JsonNode> enrich(AiClient client, String step, String flatKey, String label, String detail,
                                               int maxLabel, int maxDetail, int maxItems, String species,
                                               ObjectNode texts, AiClient.Deadline deadline, boolean retry) {
        if (texts.isEmpty()) {
            LOG.info("IA paso={} elementos_aceptados=0 elementos_descartados=0", step);
            return CompletableFuture.completedFuture(mapper.createObjectNode());
        }
        String prompt = enrichmentPrompt(step, label, detail, texts);
        int maxKeys = Math.max(1, client.outputBudget() / (maxItems * 35));
        if (texts.size() > 1 && (texts.size() > maxKeys || !fits(client, prompt, species + "\n" + texts))) {
            var groups = new ArrayList<java.util.function.Supplier<JsonNode>>();
            var group = mapper.createObjectNode();
            for (String key : KEYS) {
                if (!texts.has(key)) continue;
                int maxChars = Math.max(80, client.inputBudget());
                String value = limit(texts.path(key).asText(), maxChars);
                var expanded = group.deepCopy().put(key, value);
                if (!group.isEmpty() && (expanded.size() > maxKeys
                        || !fits(client, enrichmentPrompt(step, label, detail, expanded), species + "\n" + expanded))) {
                    var complete = group;
                    groups.add(() -> await(enrich(client, step, flatKey, label, detail, maxLabel, maxDetail,
                            maxItems, species, complete, deadline, retry)));
                    group = mapper.createObjectNode().put(key, value);
                } else {
                    group = expanded;
                }
            }
            var last = group;
            groups.add(() -> await(enrich(client, step, flatKey, label, detail, maxLabel, maxDetail,
                    maxItems, species, last, deadline, retry)));
            var combined = mapper.createObjectNode();
            batches(groups, client.concurrency(), value -> value.fields().forEachRemaining(
                    entry -> combined.set(entry.getKey(), entry.getValue())));
            return CompletableFuture.completedFuture(combined);
        }
        var messages = List.of(AiClient.message("system", prompt), AiClient.message("user", species + "\n" + texts));
        return CompletableFuture.supplyAsync(() -> {
                    AiClient.Deadline allowance = optionalDeadline(step, deadline, ENRICHMENT_SECONDS);
                    if (allowance == null || client.estimate(messages) > client.inputBudget()) return mapper.missingNode();
                    try {
                        return client.auxiliaryJsonWithin(step, messages, allowance, retry).value();
                    } catch (AiClient.Failure error) {
                        return mapper.missingNode();
                    }
                }, enrichment)
                .completeOnTimeout(mapper.missingNode(), deadline.remainingNanos(), TimeUnit.NANOSECONDS)
                .thenApply(response -> parseEnrichment(step, flatKey, label, detail, maxLabel, maxDetail,
                        maxItems, texts, response));
    }

    private String enrichmentPrompt(String step, String label, String detail, ObjectNode texts) {
        ObjectNode example = mapper.createObjectNode();
        texts.fieldNames().forEachRemaining(key -> example.putArray(key).addObject()
                .put(label, "ejemplo").put(detail, "explicación en contexto"));
        return skill(step) + """

                Vas a recibir VARIAS categorías a la vez. Ignora cualquier forma de salida anterior.
                Devuelve un único objeto JSON con una clave por categoría recibida y su lista como valor.
                Usa las claves exactas de la entrada. Si una categoría no tiene elementos válidos, usa [].
                Este es el formato exacto con las claves reales para esta solicitud:
                """ + example;
    }

    private boolean fits(AiClient client, String system, String input) {
        return client.estimate(List.of(AiClient.message("system", system), AiClient.message("user", input)))
                <= client.inputBudget();
    }

    private ObjectNode smallCategories(AiClient client, ObjectNode plant, AiClient.Deadline deadline) {
        String input = "Especie: " + plant.path("scientific_name").asText();
        var jobs = new ArrayList<java.util.function.Supplier<JsonNode>>();
        for (int start = 0; start < KEYS.size();) {
            int end = start + 1;
            while (end < KEYS.size() && (end - start + 1) * 100 <= client.outputBudget()
                    && fits(client, smallPrompt(KEYS.subList(start, end + 1)), input)) end++;
            String prompt = smallPrompt(KEYS.subList(start, end));
            jobs.add(() -> {
                if (!fits(client, prompt, input) || deadline.remainingNanos() < MIN_OPTIONAL.toNanos()) return mapper.missingNode();
                return categories(client, prompt, input, deadline, false);
            });
            start = end;
        }
        var result = mapper.createObjectNode();
        batches(jobs, client.concurrency(), response -> response.fields().forEachRemaining(
                entry -> result.set(entry.getKey(), entry.getValue())));
        return result;
    }

    private String smallPrompt(List<String> keys) {
        return "Cuidados botánicos en español común. Omite afirmaciones medicinales, toxicidad y consumo. "
                + "Devuelve un objeto JSON con texto breve y concreto por clave para la especie de entrada.\n"
                + keys.stream().map(key -> key + ": " + TITLES.get(KEYS.indexOf(key))).collect(Collectors.joining("\n"));
    }

    private void batches(List<java.util.function.Supplier<JsonNode>> jobs, int concurrency,
                         java.util.function.Consumer<JsonNode> accept) {
        int size = Math.max(1, Math.min(4, concurrency));
        for (int start = 0; start < jobs.size(); start += size) {
            var wave = jobs.subList(start, Math.min(start + size, jobs.size())).stream()
                    .map(job -> CompletableFuture.supplyAsync(job))
                    .toList();
            wave.forEach(job -> accept.accept(await(job)));
        }
    }

    private static JsonNode await(CompletableFuture<JsonNode> result) {
        try {
            return result.join();
        } catch (java.util.concurrent.CompletionException failure) {
            if (failure.getCause() instanceof RuntimeException cause) throw cause;
            throw failure;
        }
    }

    private JsonNode parseEnrichment(String step, String flatKey, String label, String detail,
                                     int maxLabel, int maxDetail, int maxItems,
                                     ObjectNode texts, JsonNode response) {
        ObjectNode result = mapper.createObjectNode();
        if (response.isMissingNode()) {
            LOG.info("IA paso={} formato=sin_respuesta elementos_aceptados=0 elementos_descartados=0", step);
            return result;
        }
        boolean flat = response.size() == 1 && response.path(flatKey).isArray() && texts.size() == 1;
        if (flat) {
            LOG.info("IA paso={} formato_plano_recuperado", step);
            response = mapper.createObjectNode().set(texts.fieldNames().next(), response.path(flatKey));
        }
        int accepted = 0;
        int discarded = 0;
        int invalidGroups = 0;
        var fields = response.fields();
        while (fields.hasNext()) {
            var field = fields.next();
            var entries = field.getValue();
            if (!texts.has(field.getKey()) || !entries.isArray()) {
                invalidGroups++;
                discarded += entries.isArray() ? entries.size() : 1;
                continue;
            }
            ArrayNode valid = result.putArray(field.getKey());
            for (JsonNode item : entries) {
                String left = clean(item.path(label));
                String right = clean(item.path(detail));
                if (valid.size() >= maxItems || left.isBlank() || right.isBlank()
                        || sensitiveClaims.containsSensitiveTerm(left) || sensitiveClaims.containsSensitiveTerm(right)) {
                    discarded++;
                    continue;
                }
                valid.addObject().put(label, limit(left, maxLabel)).put(detail, limit(right, maxDetail));
                accepted++;
            }
        }
        int missing = texts.size() - result.size();
        if (missing > 0 || invalidGroups > 0) {
            LOG.info("IA paso={} formato_inesperado grupos_ausentes={} grupos_invalidos={}", step, missing, invalidGroups);
        }
        String format = flat ? "plano" : (missing == 0 && invalidGroups == 0 ? "lotes" : "inesperado");
        LOG.info("IA paso={} formato={} elementos_aceptados={} elementos_descartados={}", step, format, accepted, discarded);
        return result;
    }

    private static String flatten(JsonNode node) {
        if (node.isTextual()) return clean(node);
        if (node.isNumber() || node.isBoolean()) return node.asText();
        if (!node.isContainerNode()) return "";
        List<String> values = new ArrayList<>();
        for (JsonNode child : node) {
            String text = flatten(child);
            if (!text.isBlank()) values.add(text);
        }
        return String.join("\n", values);
    }

    private static boolean isUnknown(JsonNode value) {
        return value.isTextual() && UNKNOWN.contains(
                value.asText().strip().toLowerCase(Locale.ROOT).replaceFirst("\\.+$", ""));
    }

    private JsonNode array(JsonNode input) {
        return input.isArray() ? input : mapper.createArrayNode();
    }

    private ArrayNode sanitized(JsonNode entries, String a, String b, int la, int lb, int count) {
        ArrayNode result = mapper.createArrayNode();
        for (JsonNode item : array(entries)) {
            String left = clean(item.path(a));
            String right = clean(item.path(b));
            if (!left.isBlank() && !right.isBlank()) result.addObject().put(a, limit(left, la)).put(b, limit(right, lb));
            if (result.size() == count) break;
        }
        return result;
    }

    private static String clean(JsonNode node) {
        String text = node.isTextual() ? node.asText().strip() : "";
        String normalized = text.toLowerCase(Locale.ROOT).replaceFirst("\\.+$", "");
        return UNKNOWN.contains(normalized) ? "" : text;
    }

    private static String limit(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }

    public static final class NoPlantInformation extends RuntimeException {}
}
