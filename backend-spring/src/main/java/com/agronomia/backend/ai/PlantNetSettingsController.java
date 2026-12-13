package com.agronomia.backend.ai;

import com.agronomia.backend.images.ApiException;
import com.agronomia.backend.user.PlantNetClient;
import com.agronomia.backend.user.UserAccounts;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/agronomia-api/api")
public class PlantNetSettingsController {
    private final UserAccounts accounts;
    private final PlantNetKeys keys;
    private final PlantNetClient plantNet;
    private final ObjectMapper mapper;

    public PlantNetSettingsController(UserAccounts accounts, PlantNetKeys keys, PlantNetClient plantNet,
                                      ObjectMapper mapper) {
        this.accounts = accounts;
        this.keys = keys;
        this.plantNet = plantNet;
        this.mapper = mapper;
    }

    @GetMapping("/plantnet/key")
    ResponseEntity<?> status(@RequestHeader(name = "Authorization", required = false) String token) {
        return ok(view(accounts.requireUser(token)));
    }

    @PutMapping("/plantnet/key")
    ResponseEntity<?> save(@RequestHeader(name = "Authorization", required = false) String token,
                           @RequestBody JsonNode body) {
        long user = accounts.requireUser(token);
        var value = body.path("api_key");
        if (!value.isTextual()) throw new ApiException(HttpStatus.BAD_REQUEST, "Falta la clave de Pl@ntNet.");
        keys.save(user, value.asText());
        return ok(view(user));
    }

    @DeleteMapping("/plantnet/key")
    ResponseEntity<?> delete(@RequestHeader(name = "Authorization", required = false) String token) {
        long user = accounts.requireUser(token);
        keys.delete(user);
        return ok(view(user));
    }

    @PostMapping("/plantnet/key/test")
    ResponseEntity<?> test(@RequestHeader(name = "Authorization", required = false) String token,
                           @RequestBody(required = false) JsonNode body) {
        long user = accounts.requireUser(token);
        String candidate = body == null ? "" : body.path("api_key").asText("");
        String stored = keys.key(user);
        String credential = !candidate.isBlank() ? candidate : stored;
        String source = !candidate.isBlank() ? "candidate" : !stored.isBlank() ? "user"
                : plantNet.configured() ? "system" : "none";
        var probe = plantNet.probe(credential);
        return ok(mapper.createObjectNode()
                .put("ok", true)
                .put("source", source)
                .put("account", probe.account())
                .put("plan", probe.plan())
                .put("status", probe.status())
                .put("latency_ms", probe.latencyMs()));
    }

    private ObjectNode view(long user) {
        String suffix = keys.suffix(user);
        boolean own = !suffix.isEmpty();
        boolean system = plantNet.configured();
        return mapper.createObjectNode()
                .put("user_configured", own)
                .put("system_configured", system)
                .put("source", own ? "user" : system ? "system" : "none")
                .put("key_suffix", suffix);
    }

    private static ResponseEntity<?> ok(Object body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
