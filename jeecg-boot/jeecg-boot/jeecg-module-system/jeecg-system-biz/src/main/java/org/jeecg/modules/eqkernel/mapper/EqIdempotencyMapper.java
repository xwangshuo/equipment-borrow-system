package org.jeecg.modules.eqkernel.mapper;

import java.util.Date;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqkernel.entity.EqIdempotency;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface EqIdempotencyMapper extends BaseMapper<EqIdempotency> {

    /** 原子占位：返回 1 表示本次请求拿到处理权，0 表示 Key 已存在 */
    @Insert("INSERT IGNORE INTO eq_idempotency" +
            " (idempotency_key, request_hash, status, expires_at, created_at, updated_at) VALUES" +
            " (#{key}, #{requestHash}, 'IN_PROGRESS', #{expiresAt}, NOW(3), NOW(3))")
    int tryBegin(@Param("key") String key,
                 @Param("requestHash") String requestHash,
                 @Param("expiresAt") Date expiresAt);

    @Update("UPDATE eq_idempotency SET response_json = #{responseJson}, status = 'DONE', updated_at = NOW(3)" +
            " WHERE idempotency_key = #{key} AND status = 'IN_PROGRESS'")
    int markDone(@Param("key") String key, @Param("responseJson") String responseJson);

    @Delete("DELETE FROM eq_idempotency WHERE idempotency_key = #{key} AND status = 'IN_PROGRESS'")
    int release(@Param("key") String key);
}
