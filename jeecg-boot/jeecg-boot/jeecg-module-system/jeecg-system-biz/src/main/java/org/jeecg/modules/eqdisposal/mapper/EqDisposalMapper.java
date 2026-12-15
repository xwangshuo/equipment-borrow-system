package org.jeecg.modules.eqdisposal.mapper;

import java.util.Date;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqdisposal.entity.EqDisposal;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: eq_disposal
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface EqDisposalMapper extends BaseMapper<EqDisposal> {

    /** 鉴定状态 CAS：待鉴定 -> 已批准/已驳回，重复提交只有一个请求能生效 */
    @Update("UPDATE eq_disposal SET status = #{toStatus}, appraiser = #{appraiser}, appraise_time = #{appraiseTime}, " +
            "approve_remark = #{remark}, update_by = #{operator}, update_time = #{appraiseTime} " +
            "WHERE id = #{id} AND status = '0' AND del_flag = 0")
    int markAppraised(@Param("id") String id,
                      @Param("toStatus") String toStatus,
                      @Param("appraiser") String appraiser,
                      @Param("appraiseTime") Date appraiseTime,
                      @Param("remark") String remark,
                      @Param("operator") String operator);

    /** 处置状态 CAS：只有“已批准”的报废单能进入“已处置”，重复提交只有一个请求能成功 */
    @Update("UPDATE eq_disposal SET status = '3', finish_time = NOW(), update_by = #{username}, update_time = NOW() " +
            "WHERE id = #{id} AND status = '1' AND del_flag = 0")
    int markDisposed(@Param("id") String id, @Param("username") String username);

    /** 报废处置：减少设备总量，并按"剩余总量 - 在借数"重算可借量（MySQL 单条 UPDATE 中 total_num 已是减后的新值） */
    @Update("UPDATE eq_equipment SET total_num = GREATEST(total_num - #{num}, 0), " +
            "available_num = CASE WHEN status = '1' THEN GREATEST(total_num - #{onLoan}, 0) ELSE 0 END, " +
            "update_time = NOW() WHERE id = #{equipmentId} AND del_flag = 0")
    int deductTotal(@Param("equipmentId") String equipmentId, @Param("num") Integer num, @Param("onLoan") Integer onLoan);

    /** 全部报废后把设备状态置为报废 */
    @Update("UPDATE eq_equipment SET status = '4', available_num = 0, update_time = NOW() " +
            "WHERE id = #{equipmentId} AND del_flag = 0 AND total_num <= 0")
    int markScrapped(@Param("equipmentId") String equipmentId);
}
