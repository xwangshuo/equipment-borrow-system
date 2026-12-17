package org.jeecg.modules.eqsmart.domain;

import java.util.List;

/**
 * 智配场景模板（蓝图 2.1 固定 6 个场景）。
 */
public class SceneTemplate {

    /** 场景 key */
    private String key;
    /** 场景名称 */
    private String name;
    /** 图标标识（前端按本地已打包图标映射） */
    private String icon;
    /** 场景描述 */
    private String desc;
    /** 设备需求清单 */
    private List<SceneItem> items;
    /** 场地关键词（场地名称/楼栋包含即命中） */
    private List<String> roomKeywords;
    /** 场景提示 */
    private List<String> tips;

    public SceneTemplate() {
    }

    public SceneTemplate(String key, String name, String icon, String desc, List<SceneItem> items,
                         List<String> roomKeywords, List<String> tips) {
        this.key = key;
        this.name = name;
        this.icon = icon;
        this.desc = desc;
        this.items = items;
        this.roomKeywords = roomKeywords;
        this.tips = tips;
    }

    public String getKey() {
        return key;
    }

    public String getName() {
        return name;
    }

    public String getIcon() {
        return icon;
    }

    public String getDesc() {
        return desc;
    }

    public List<SceneItem> getItems() {
        return items;
    }

    public List<String> getRoomKeywords() {
        return roomKeywords;
    }

    public List<String> getTips() {
        return tips;
    }
}
