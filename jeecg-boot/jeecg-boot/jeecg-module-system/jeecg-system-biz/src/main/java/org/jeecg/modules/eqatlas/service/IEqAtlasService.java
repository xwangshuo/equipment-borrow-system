package org.jeecg.modules.eqatlas.service;

import java.util.Map;

/**
 * 资源智图业务接口。
 */
public interface IEqAtlasService {

    /**
     * 资源智图总览：汇总指标 + 建筑/房间视图 + 未归属设备点位。
     * 口径见蓝图 1.1 / 1.2。
     */
    Map<String, Object> overview();
}
