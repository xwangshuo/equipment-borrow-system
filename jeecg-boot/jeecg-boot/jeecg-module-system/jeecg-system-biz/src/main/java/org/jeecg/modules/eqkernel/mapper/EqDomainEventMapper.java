package org.jeecg.modules.eqkernel.mapper;

import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqkernel.entity.EqDomainEvent;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface EqDomainEventMapper extends BaseMapper<EqDomainEvent> {

    @Select("SELECT * FROM eq_domain_event WHERE status = 'PENDING' "
            + "AND (next_retry_at IS NULL OR next_retry_at <= NOW(3)) "
            + "ORDER BY created_at LIMIT #{limit}")
    List<EqDomainEvent> selectDue(@Param("limit") int limit);

    /** 抢单：多实例只有一个能把 PENDING 改成 SENDING。 */
    @Update("UPDATE eq_domain_event SET status = 'SENDING', updated_at = NOW(3) "
            + "WHERE id = #{id} AND status = 'PENDING'")
    int claim(@Param("id") String id);

    /** 回收卡在 SENDING 的僵尸事件，避免实例崩溃后事件永久丢失。 */
    @Update("UPDATE eq_domain_event SET status = 'PENDING', next_retry_at = NOW(3), updated_at = NOW(3) "
            + "WHERE status = 'SENDING' AND updated_at < DATE_SUB(NOW(3), INTERVAL 5 MINUTE)")
    int recoverStale();

    @Update("UPDATE eq_domain_event SET status = 'PUBLISHED', published_at = NOW(3), last_error = NULL "
            + "WHERE id = #{id} AND status = 'SENDING'")
    int markPublished(@Param("id") String id);

    @Update("UPDATE eq_domain_event SET status = 'PENDING', retry_count = retry_count + 1, "
            + "next_retry_at = #{nextRetryAt}, last_error = #{error} WHERE id = #{id} AND status = 'SENDING'")
    int markRetry(@Param("id") String id, @Param("nextRetryAt") Date nextRetryAt, @Param("error") String error);

    @Update("UPDATE eq_domain_event SET status = 'FAILED', last_error = #{error} "
            + "WHERE id = #{id} AND status = 'SENDING'")
    int markFailed(@Param("id") String id, @Param("error") String error);
}
