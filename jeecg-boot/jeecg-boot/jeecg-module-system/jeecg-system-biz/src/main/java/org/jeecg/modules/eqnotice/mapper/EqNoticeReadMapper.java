package org.jeecg.modules.eqnotice.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.jeecg.modules.eqnotice.entity.EqNoticeRead;

/**
 * @Description: 通知已读明细
 * @Author: jeecg-boot
 * @Date:   2026-12-10
 * @Version: V1.0
 */
public interface EqNoticeReadMapper extends BaseMapper<EqNoticeRead> {

    /** 某人是否读过某条通知 */
    @Select("SELECT COUNT(*) FROM eq_notice_read WHERE notice_id = #{noticeId} AND user_id = #{userId}")
    int countRead(@Param("noticeId") String noticeId, @Param("userId") String userId);

    /** 某条通知的阅读人数 */
    @Select("SELECT COUNT(DISTINCT user_id) FROM eq_notice_read WHERE notice_id = #{noticeId}")
    int countReaders(@Param("noticeId") String noticeId);

    /** 全员公告的应读人数：启用状态的系统用户 */
    @Select("SELECT COUNT(*) FROM sys_user WHERE del_flag = 0 AND status = 1")
    int countActiveUsers();

    /** 批量查询当前用户已读的通知ID，用于列表回填 isRead */
    @Select("<script>SELECT notice_id FROM eq_notice_read WHERE user_id = #{userId} AND notice_id IN " +
            "<foreach collection='noticeIds' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<String> listReadNoticeIds(@Param("userId") String userId, @Param("noticeIds") List<String> noticeIds);
}
