package org.jeecg.modules.eqai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * @Description: 实验室智能助手问答知识
 */
@Data
@TableName("eq_ai_faq")
public class EqAiFaq implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String category;

    private String question;

    /** 命中关键词，逗号分隔 */
    private String keywords;

    private String answer;

    private Integer sortNo;

    private Date createTime;

    private Integer delFlag;
}
