package org.jeecg.modules.eqroom.service;

import java.util.List;

import org.jeecg.modules.eqroom.entity.EqRoom;

import com.baomidou.mybatisplus.extension.service.IService;

/**
 * @Description: 场地台账
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
public interface IEqRoomService extends IService<EqRoom> {

    /** 开放中的场地（预约下拉用） */
    List<EqRoom> listOpenRooms();
}
