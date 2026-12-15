package org.jeecg.modules.eqkernel.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.function.Supplier;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.eqkernel.entity.EqIdempotency;
import org.jeecg.modules.eqkernel.mapper.EqIdempotencyMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 幂等执行器：同一 key + 同一请求体只执行一次，成功后返回缓存结果。
 * 用 INSERT IGNORE 原子占位；业务失败时释放占位，允许用户重试。
 */
@Service
public class EqIdempotencyService {

    private static final long TTL_MS = 24L * 60 * 60 * 1000;

    @Autowired
    private EqIdempotencyMapper idempotencyMapper;
    @Autowired
    private ObjectMapper objectMapper;

    public String execute(String key, String requestHash, Supplier<String> action) {
        if (key == null || key.trim().isEmpty()) {
            return action.get();
        }
        String safeKey = key.trim();
        for (int attempt = 0; attempt < 2; attempt++) {
            Date expiresAt = new Date(System.currentTimeMillis() + TTL_MS);
            int inserted = idempotencyMapper.tryBegin(safeKey, requestHash, expiresAt);
            if (inserted == 1) {
                try {
                    String result = action.get();
                    idempotencyMapper.markDone(safeKey, toJson(result));
                    return result;
                } catch (RuntimeException e) {
                    idempotencyMapper.release(safeKey);
                    throw e;
                }
            }
            EqIdempotency existing = idempotencyMapper.selectById(safeKey);
            if (existing == null) {
                continue;
            }
            if (!requestHash.equals(existing.getRequestHash())) {
                throw new JeecgBootException("同一个幂等键不能用于不同请求");
            }
            if (existing.getExpiresAt() != null && existing.getExpiresAt().before(new Date())) {
                idempotencyMapper.deleteById(safeKey);
                continue;
            }
            if ("DONE".equals(existing.getStatus())) {
                return fromJson(existing.getResponseJson());
            }
            throw new JeecgBootException("请求正在处理中，请稍后重试");
        }
        throw new JeecgBootException("请求正在处理中，请稍后重试");
    }

    public static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    private String toJson(String value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("幂等响应序列化失败", e);
        }
    }

    private String fromJson(String json) {
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, String.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("幂等响应反序列化失败", e);
        }
    }
}
