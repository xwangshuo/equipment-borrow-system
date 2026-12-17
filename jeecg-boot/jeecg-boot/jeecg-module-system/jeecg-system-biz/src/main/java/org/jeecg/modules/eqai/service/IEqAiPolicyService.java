package org.jeecg.modules.eqai.service;

import org.jeecg.modules.eqai.dto.EqAiPolicyRequest;

import java.util.Map;

/**
 * 制度问答：使用用户自带 API Key 直连 OpenAI 兼容接口（默认 DeepSeek）。
 */
public interface IEqAiPolicyService {

    /**
     * 发起一次制度问答，返回 { answer, model, elapsedMs, source }。
     * 校验失败抛出 IllegalArgumentException / IllegalStateException（消息可直接展示给用户，不含密钥）。
     */
    Map<String, Object> ask(EqAiPolicyRequest request);
}