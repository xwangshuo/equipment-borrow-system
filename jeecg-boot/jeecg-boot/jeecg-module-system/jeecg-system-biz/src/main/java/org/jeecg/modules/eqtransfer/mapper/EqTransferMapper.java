package org.jeecg.modules.eqtransfer.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.eqtransfer.entity.EqTransfer;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @Description: eq_transfer
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface EqTransferMapper extends BaseMapper<EqTransfer> {

    /** 调拨完成后更新设备存放位置 */
    @Update("UPDATE eq_equipment SET location = #{toLocation}, update_time = NOW() " +
            "WHERE id = #{equipmentId} AND del_flag = 0")
    int updateLocation(@Param("equipmentId") String equipmentId, @Param("toLocation") String toLocation);
}
