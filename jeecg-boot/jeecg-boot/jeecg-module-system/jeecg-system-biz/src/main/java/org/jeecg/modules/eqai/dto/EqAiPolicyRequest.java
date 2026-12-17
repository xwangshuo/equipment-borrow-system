package org.jeecg.modules.eqai.dto;

import java.util.List;

/**
 * 制度问答（自带 API Key）请求体。
 * apiKey 由前端每次请求携带（仅存于用户浏览器 localStorage），服务端不落库、不写日志。
 */
public class EqAiPolicyRequest {

    /** 当前问题 */
    private String question;
    /** 用户自带的模型 API Key（可空：服务端配置了默认 Key 时兜底） */
    private String apiKey;
    /** OpenAI 兼容 API 地址（可空：默认 DeepSeek https://api.deepseek.com/v1） */
    private String baseUrl;
    /** 模型名（可空：默认 deepseek-chat） */
    private String model;
    /** 最近若干轮对话上下文（只允许 user / assistant） */
    private List<ChatMessage> history;

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public List<ChatMessage> getHistory() {
        return history;
    }

    public void setHistory(List<ChatMessage> history) {
        this.history = history;
    }

    /** 历史消息（role: user / assistant） */
    public static class ChatMessage {
        private String role;
        private String content;

        public ChatMessage() {
        }

        public ChatMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}