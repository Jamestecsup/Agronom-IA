package com.agronomia.backend.ai;

import com.agronomia.backend.images.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlantNetKeysTest {
    private EmbeddedDatabase database;
    private PlantNetKeys store;

    @BeforeEach
    void createSchema() throws Exception {
        database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        var db = new JdbcTemplate(database);
        db.execute("SET MODE MySQL");
        db.execute("CREATE TABLE auth_user(id INT PRIMARY KEY)");
        db.update("INSERT INTO auth_user VALUES (1),(2)");
        try (var connection = database.getConnection()) {
            ScriptUtils.executeSqlScript(connection,
                    new ClassPathResource("db/migration/V4__credenciales_plantnet.sql"));
        }
        store = new PlantNetKeys(db, new ProviderKeys(new ObjectMapper(),
                Base64.getEncoder().encodeToString(new byte[32]), "v1", ""));
    }

    @AfterEach
    void stop() { if (database != null) database.shutdown(); }

    @Test
    void storesEncryptedKeyPerUserAndDeletesIt() {
        assertThat(store.key(1)).isEmpty();
        assertThat(store.suffix(1)).isEmpty();
        assertThat(store.save(1, "plantnet-secret-1234")).isEqualTo("1234");
        assertThat(store.key(1)).isEqualTo("plantnet-secret-1234");
        assertThat(store.suffix(1)).isEqualTo("1234");
        assertThat(store.key(2)).isEmpty();
        assertThat(store.save(1, "plantnet-secret-5678")).isEqualTo("5678");
        assertThat(store.key(1)).isEqualTo("plantnet-secret-5678");
        store.delete(1);
        assertThat(store.key(1)).isEmpty();
    }

    @Test
    void rejectsInvalidOrBlankKeys() {
        assertThatThrownBy(() -> store.save(1, "corta")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> store.save(1, "clave con espacios")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> store.save(1, null)).isInstanceOf(ApiException.class);
    }
}
