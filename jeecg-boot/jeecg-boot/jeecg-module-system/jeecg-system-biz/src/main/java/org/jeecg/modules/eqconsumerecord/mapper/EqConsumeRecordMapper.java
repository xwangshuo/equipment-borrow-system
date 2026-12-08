package org.jeecg.modules.eqconsumerecord.mapper;

import java.util.Date;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqconsumerecord.entity.EqConsumeRecord;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: eq_consume_record
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface EqConsumeRecordMapper extends BaseMapper<EqConsumeRecord> {

    /**
     * 发放：状态 0→1 的条件更新。
     * 同一单据被连点/重放时只有一个请求能把 0 改成 1，其余更新 0 行后回滚，
     * 避免“先查状态再 updateById”的检查-执行间隙导致重复扣库存。
     */
    @Update("UPDATE eq_consume_record SET status = '1', issuer = #{issuer}, issue_time = #{issueTime}, "
            + "update_by = #{updateBy}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND status = '0' AND del_flag = 0")
    int casIssue(@Param("id") String id, @Param("issuer") String issuer,
                 @Param("issueTime") Date issueTime, @Param("updateBy") String updateBy,
                 @Param("updateTime") Date updateTime);

    /** 驳回：状态 0→2 的条件更新 */
    @Update("UPDATE eq_consume_record SET status = '2', issuer = #{issuer}, remark = #{remark}, "
            + "update_by = #{updateBy}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND status = '0' AND del_flag = 0")
    int casReject(@Param("id") String id, @Param("issuer") String issuer, @Param("remark") String remark,
                  @Param("updateBy") String updateBy, @Param("updateTime") Date updateTime);

    /** 退回：状态 1→3 的条件更新，防止重复回补库存 */
    @Update("UPDATE eq_consume_record SET status = '3', update_by = #{updateBy}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND status = '1' AND del_flag = 0")
    int casReturn(@Param("id") String id, @Param("updateBy") String updateBy,
                  @Param("updateTime") Date updateTime);
}
