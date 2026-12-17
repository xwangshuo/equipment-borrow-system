package org.jeecg.modules.eqai.tool;

import java.util.List;

/**
 * 智能助手工具描述：注册表中的一项可调用工具。
 * 所有工具均为只读（readOnly=true），不产生写库/审批等副作用。
 */
public class EqAiTool {

    /** 英文点分工具名，如 equipment.inventory */
    private String name;

    /** 中文展示名 */
    private String label;

    /** 工具能力说明 */
    private String description;

    /** 对应助手内部意图标识 */
    private String intent;

    /** 示例问法（2-3 条） */
    private List<String> samples;

    /** 是否只读工具，恒为 true */
    private Boolean readOnly = Boolean.TRUE;

    public EqAiTool() {
    }

    public EqAiTool(String name, String label, String description, String intent, List<String> samples) {
        this.name = name;
        this.label = label;
        this.description = description;
        this.intent = intent;
        this.samples = samples;
        this.readOnly = Boolean.TRUE;
    }

    public String getName() {
        return name;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public String getIntent() {
        return intent;
    }

    public List<String> getSamples() {
        return samples;
    }

    public Boolean getReadOnly() {
        return readOnly;
    }
}
