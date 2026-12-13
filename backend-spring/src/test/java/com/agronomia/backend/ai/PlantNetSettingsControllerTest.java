package com.agronomia.backend.ai;

import com.agronomia.backend.images.ApiException;
import com.agronomia.backend.images.ApiExceptionHandler;
import com.agronomia.backend.user.PlantNetClient;
import com.agronomia.backend.user.UserAccounts;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PlantNetSettingsControllerTest {
    private static final String API = "/agronomia-api/api/plantnet/key";

    @Test
    void protectsAndDescribesThePlantNetCredential() throws Exception {
        var accounts = mock(UserAccounts.class);
        when(accounts.requireUser(null)).thenThrow(new ApiException(HttpStatus.UNAUTHORIZED, "Sesión requerida."));
        when(accounts.requireUser("Bearer A")).thenReturn(1L);
        var keys = mock(PlantNetKeys.class);
        when(keys.suffix(1L)).thenReturn("1234");
        var plantNet = mock(PlantNetClient.class);
        when(plantNet.configured()).thenReturn(true);
        var http = MockMvcBuilders.standaloneSetup(
                        new PlantNetSettingsController(accounts, keys, plantNet, new ObjectMapper()))
                .setControllerAdvice(new ApiExceptionHandler()).build();

        http.perform(get(API)).andExpect(status().isUnauthorized());
        http.perform(get(API).header("Authorization", "Bearer A"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.source").value("user"))
                .andExpect(jsonPath("$.user_configured").value(true))
                .andExpect(jsonPath("$.system_configured").value(true))
                .andExpect(jsonPath("$.key_suffix").value("1234"));
        http.perform(put(API).header("Authorization", "Bearer A").contentType("application/json")
                        .content("{\"api_key\":\"plantnet-secret-1234\"}"))
                .andExpect(status().isOk());
        verify(keys).save(1L, "plantnet-secret-1234");
        http.perform(put(API).header("Authorization", "Bearer A").contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest());
        http.perform(delete(API).header("Authorization", "Bearer A")).andExpect(status().isOk());
        verify(keys).delete(1L);
    }

    @Test
    void probesACandidateOrTheStoredKey() throws Exception {
        var accounts = mock(UserAccounts.class);
        when(accounts.requireUser("Bearer A")).thenReturn(1L);
        var keys = mock(PlantNetKeys.class);
        when(keys.key(1L)).thenReturn("stored-secret");
        var plantNet = mock(PlantNetClient.class);
        when(plantNet.probe("candidate-secret")).thenReturn(new PlantNetClient.Probe("huerto", "free", "active", 42));
        when(plantNet.probe("stored-secret")).thenReturn(new PlantNetClient.Probe("huerto", "free", "active", 30));
        var http = MockMvcBuilders.standaloneSetup(
                        new PlantNetSettingsController(accounts, keys, plantNet, new ObjectMapper()))
                .setControllerAdvice(new ApiExceptionHandler()).build();

        http.perform(post(API + "/test").header("Authorization", "Bearer A")
                        .contentType("application/json").content("{\"api_key\":\"candidate-secret\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.source").value("candidate"))
                .andExpect(jsonPath("$.plan").value("free"))
                .andExpect(jsonPath("$.latency_ms").value(42));
        http.perform(post(API + "/test").header("Authorization", "Bearer A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("user"))
                .andExpect(jsonPath("$.latency_ms").value(30));
        verify(plantNet).probe("candidate-secret");
        verify(plantNet).probe("stored-secret");
    }
}
