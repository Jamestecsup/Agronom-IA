package com.agronomia.backend.ai;

import com.agronomia.backend.images.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Clave de Pl@ntNet por usuario, cifrada con el mismo esquema que los proveedores de IA. */
@Service
public class PlantNetKeys {
    private static final String CREDENTIAL = "plantnet";
    private final JdbcTemplate db;
    private final ProviderKeys keys;

    public PlantNetKeys(JdbcTemplate db, ProviderKeys keys) {
        this.db = db;
        this.keys = keys;
    }

    /** Sufijo de la clave propia del usuario, o cadena vacía si no tiene. */
    public String suffix(long owner) {
        return db.query("SELECT sufijo FROM credenciales_plantnet WHERE usuario_id=?",
                        (rs, i) -> rs.getString(1), owner)
                .stream().findFirst().orElse("");
    }

    /** Clave descifrada del usuario, o cadena vacía si no tiene clave propia. */
    public String key(long owner) {
        return db.query("SELECT clave_cifrada,nonce,kid,sufijo FROM credenciales_plantnet WHERE usuario_id=?",
                        (rs, i) -> new ProviderKeys.Secret(rs.getBytes("nonce"), rs.getBytes("clave_cifrada"),
                                rs.getString("kid"), rs.getString("sufijo")), owner)
                .stream().findFirst()
                .map(secret -> keys.decrypt(owner, CREDENTIAL, secret))
                .orElse("");
    }

    @Transactional
    public String save(long owner, String raw) {
        String value = raw == null ? "" : raw.strip();
        if (!value.matches("[!-~]{8,1024}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La clave de Pl@ntNet no es válida.");
        }
        lock(owner);
        var secret = keys.encrypt(owner, CREDENTIAL, value);
        var now = LocalDateTime.now(ZoneOffset.UTC);
        if (exists(owner)) {
            db.update("""
                    UPDATE credenciales_plantnet SET clave_cifrada=?,nonce=?,kid=?,sufijo=?,actualizado_en=?
                    WHERE usuario_id=?
                    """, secret.value(), secret.nonce(), secret.kid(), secret.suffix(), now, owner);
        } else {
            db.update("""
                    INSERT INTO credenciales_plantnet(usuario_id,clave_cifrada,nonce,kid,sufijo,actualizado_en)
                    VALUES(?,?,?,?,?,?)
                    """, owner, secret.value(), secret.nonce(), secret.kid(), secret.suffix(), now);
        }
        return secret.suffix();
    }

    @Transactional
    public void delete(long owner) {
        lock(owner);
        db.update("DELETE FROM credenciales_plantnet WHERE usuario_id=?", owner);
    }

    private boolean exists(long owner) {
        return db.queryForObject("SELECT COUNT(*) FROM credenciales_plantnet WHERE usuario_id=?",
                Integer.class, owner) > 0;
    }

    private void lock(long owner) {
        db.queryForObject("SELECT id FROM auth_user WHERE id=? FOR UPDATE", Long.class, owner);
    }
}
