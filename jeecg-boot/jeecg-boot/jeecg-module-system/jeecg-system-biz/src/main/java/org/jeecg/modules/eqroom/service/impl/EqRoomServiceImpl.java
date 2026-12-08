package org.jeecg.modules.eqroom.service.impl;

import java.util.List;

import org.jeecg.modules.eqroom.entity.EqRoom;
import org.jeecg.modules.eqroom.mapper.EqRoomMapper;
import org.jeecg.modules.eqroom.service.IEqRoomService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

/**
 * @Description: 场地台账业务实现
 * @Author: jeecg-boot
 * @Date:   2026-12-08
 * @Version: V1.0
 */
@Service
public class EqRoomServiceImpl extends ServiceImpl<EqRoomMapper, EqRoom> implements IEqRoomService {

    @Autowired
    private EqRoomMapper roomMapper;

    @Override
    public List<EqRoom> listOpenRooms() {
        return roomMapper.listOpenRooms();
    }
}
