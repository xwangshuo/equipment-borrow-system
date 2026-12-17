package org.jeecg.modules.eqsmart.domain;

/**
 * 场景内的单项设备需求。
 */
public class SceneItem {

    /** 设备名称（与台账 equipment_name 做包含匹配） */
    private String name;
    /** 需要数量 */
    private int need;

    public SceneItem() {
    }

    public SceneItem(String name, int need) {
        this.name = name;
        this.need = need;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getNeed() {
        return need;
    }

    public void setNeed(int need) {
        this.need = need;
    }
}
