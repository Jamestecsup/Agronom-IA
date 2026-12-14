package com.agronomia.backend.user;

import com.agronomia.backend.ai.PlantNetKeys;
import com.agronomia.backend.images.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserPlantsDeletionTest {
    private static final long USER = 7L;
    private final ObjectMapper json = new ObjectMapper();
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final PlatformTransactionManager manager = mock(PlatformTransactionManager.class);
    @TempDir Path storage;

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void deletesSelectedPlantChatAndKeepsPhotosSharedWithAnotherPlant() throws Exception {
        String batch = UUID.randomUUID().toString();
        var plant = plant(batch);
        String progress = "progress/" + plant.publicId() + "/" + UUID.randomUUID() + ".jpg";
        String cover = batch + "/" + UUID.randomUUID() + ".jpeg";
        Path progressFile = photo(progress);
        Path coverFile = photo(cover);
        lockAccount();
        when(jdbc.query(contains("SELECT * FROM identificaciones_planta WHERE id=? AND user_id=?"),
                any(RowMapper.class), anyString(), eq(USER))).thenReturn(List.of(plant));
        when(jdbc.queryForList("SELECT relative_path FROM imagenes_progreso_chat WHERE user_id=? AND plant_id=?",
                String.class, USER, plant.id())).thenReturn(List.of(progress));
        when(jdbc.queryForObject("SELECT COUNT(*) FROM identificaciones_planta WHERE user_id=? AND batch_id=? AND id<>?",
                Long.class, USER, batch, plant.id())).thenReturn(1L);
        when(jdbc.queryForObject("SELECT COUNT(*) FROM identificaciones_planta WHERE user_id=? AND batch_id=?",
                Long.class, USER, batch)).thenReturn(1L);

        service().deletePlant(USER, plant.publicId());

        assertThat(progressFile).doesNotExist();
        assertThat(coverFile).exists();
        verify(jdbc).update("DELETE FROM mensajes_chat WHERE user_id=? AND session_id=?", USER, plant.sessionId());
        verify(jdbc).update("DELETE FROM identificaciones_planta WHERE user_id=? AND id=?", USER, plant.id());
        verify(jdbc, never()).update("DELETE FROM imagenes_planta WHERE user_id=? AND batch_id=?", USER, batch);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void deletesAllPlantsAndTheirChatsOnlyAfterConfirmation() throws Exception {
        String batch = UUID.randomUUID().toString();
        var plant = plant(batch);
        String progress = "progress/" + plant.publicId() + "/" + UUID.randomUUID() + ".png";
        String cover = batch + "/" + UUID.randomUUID() + ".jpeg";
        Path progressFile = photo(progress);
        Path coverFile = photo(cover);
        lockAccount();
        when(jdbc.query(contains("SELECT * FROM identificaciones_planta WHERE user_id=?"),
                any(RowMapper.class), eq(USER))).thenReturn(List.of(plant));
        when(jdbc.queryForList("SELECT relative_path FROM imagenes_progreso_chat WHERE user_id=?",
                String.class, USER)).thenReturn(List.of(progress));
        when(jdbc.queryForList("SELECT relative_path FROM imagenes_planta WHERE user_id=?",
                String.class, USER)).thenReturn(List.of(cover));

        assertThatThrownBy(() -> service().deleteAllPlants(USER, false))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.status()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThat(progressFile).exists();
        assertThat(coverFile).exists();

        service().deleteAllPlants(USER, true);

        assertThat(progressFile).doesNotExist();
        assertThat(coverFile).doesNotExist();
        verify(jdbc).update("DELETE FROM mensajes_chat WHERE user_id=? AND session_id=?", USER, plant.sessionId());
        verify(jdbc).update("DELETE FROM identificaciones_planta WHERE user_id=?", USER);
        verify(jdbc).update("DELETE FROM imagenes_planta WHERE user_id=?", USER);
    }

    private void lockAccount() {
        when(jdbc.queryForObject("SELECT id FROM auth_user WHERE id=? FOR UPDATE", Long.class, USER))
                .thenReturn(USER);
    }

    private Path photo(String relative) throws Exception {
        Path file = storage.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, "foto sintética");
        return file;
    }

    private UserPlants.StoredPlant plant(String batch) {
        return new UserPlants.StoredPlant(UserPlants.newId(), batch, "Helianthus annuus", "girasol",
                "Asteraceae", 0.7, "", json.createObjectNode());
    }

    @SuppressWarnings("unchecked")
    private UserPlants service() {
        when(manager.getTransaction(any())).thenAnswer(call -> new SimpleTransactionStatus());
        return new UserPlants(jdbc, json, mock(PlantCards.class), mock(PlantNetClient.class),
                mock(PlantNetKeys.class), new UserFiles(storage.toString()), manager);
    }
}
