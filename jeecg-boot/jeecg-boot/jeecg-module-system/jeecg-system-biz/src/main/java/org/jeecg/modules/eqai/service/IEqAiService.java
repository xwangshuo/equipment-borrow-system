package org.jeecg.modules.eqai.service;

import org.jeecg.common.system.vo.LoginUser;

import java.util.Map;

/**
 * @Description: 实验室智能助手（意图识别 + 实时数据查询 + 规则知识库）
 */
public interface IEqAiService {

    /**
     * 回答一个问题
     *
     * @param question 用户自然语言问题
     * @param user     当前登录用户，可为空
     * @return intent / answer / items / suggestions
     */
    Map<String, Object> ask(String question, LoginUser user);
}
