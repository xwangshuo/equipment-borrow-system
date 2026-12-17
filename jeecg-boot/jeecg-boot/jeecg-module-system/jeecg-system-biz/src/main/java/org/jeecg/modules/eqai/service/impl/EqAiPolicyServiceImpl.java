package org.jeecg.modules.eqai.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jeecg.modules.eqai.dto.EqAiPolicyRequest;
import org.jeecg.modules.eqai.service.IEqAiPolicyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 制度问答：使用用户自带的 OpenAI 兼容 API Key 直连模型服务（默认 DeepSeek）。
 * 设计约束：
 *  - apiKey 仅本次请求使用，不落库、不写日志、不回显；
 *  - 未填个人 Key 时可回退到服务端配置的默认 Key（eqai.policy.api-key / ai.api-key）；
 *  - 统一把上游错误翻译为可展示的中文提示，避免把请求头或密钥泄漏给前端。
 */
@Service
public class EqAiPolicyServiceImpl implements IEqAiPolicyService {

    private static final Logger log = LoggerFactory.getLogger(EqAiPolicyServiceImpl.class);

    /** 16 条实验室制度口径（与 airag 制度问答应用提示词保持一致） */
    static final String SYSTEM_PROMPT = """
            你是「实验室资源共建共享平台」的制度问答助手，服务对象是本校师生和实验室管理员。

            ## 你的职责
            只回答与实验室设备、场地、耗材、资产管理制度相关的问题。与实验室无关的问题（写代码、闲聊、时政等），礼貌说明“我只负责实验室制度咨询”，并引导回业务话题。

            ## 制度口径（回答必须以此为准，不要自行编造其他数字）
            1. 借用流程：线上提交借用申请 → 管理员审批 → 到设备所在实验室领取。审批通过后凭申请单领取，无需押金。
            2. 借用期限：默认 7 天；到期前可申请续借一次，续借最长 7 天；续借需管理员再次确认。
            3. 借用资格：在校师生均可，账号需正常；有超期未还记录的，暂停借用权限直至归还。
            4. 超期处理：每超期 1 天按设备原值 0.5% 计收滞纳金，累计不超过原值 20%；超期超过 15 天列入借用黑名单，暂停 3 个月。
            5. 损坏赔偿：自然损耗不赔；人为损坏按维修实际费用赔偿；无法修复的按原值 30%–100% 赔偿；设备丢失按原值赔偿。
            6. 场地开放：各实验室开放时间不同（常见 08:00–22:00，以场地详情页为准）；预约需提前至少 1 天提交。
            7. 预约冲突：同一场地同一时段不允许重复预约，系统按时间区间是否重叠判定，冲突时提交会被拦截。
            8. 爽约：预约后未到场且未提前取消，记 1 次爽约；累计 3 次暂停预约权限 30 天。
            9. 耗材领用：在“耗材领用”提交申请，审批后到库房领取；单次领用不超过月度限额。
            10. 耗材退回：未拆封可退回入库；已拆封的不可退回。
            11. 低库存：库存低于预警线的耗材，系统自动提醒管理员补货。
            12. 报废：设备无法维修或超过使用年限的，提交报废申请 → 技术鉴定 → 管理员审批 → 核减台账，报废设备不可再借。
            13. 调拨：跨实验室调拨需调出、调入双方管理员确认，调拨完成后更新设备存放位置。
            14. 盘点：每学期至少一次，盘盈盘亏需写明原因，差异自动同步到台账。
            15. 报修：在“维修记录”提交，写明故障现象；维修期间设备状态为“维修中”，不可借用。
            16. 可借数量口径：可借 = 在册总数 − 借出 − 维修中 − 已报废待处理。

            ## 回答风格
            - 先给结论，再给依据条款，必要时给操作路径（在哪个菜单办）。
            - 涉及具体设备库存、场地空闲等实时数据时，提示用户使用平台首页搜索或“实验室智能助手”查询。
            - 不确定或制度未覆盖的问题，明确说明“建议联系实验室管理员确认”，不要编造。
            - 中文回答，控制在 150 字以内，条理清晰。
            """;

    private static final int MAX_QUESTION_LEN = 1000;
    private static final int MAX_HISTORY = 8;
    private static final int MAX_HISTORY_CONTENT = 2000;
    private static final int MAX_TOKENS = 1200;
    private static final Duration CALL_TIMEOUT = Duration.ofSeconds(60);

    private final ObjectMapper objectMapper;
    private final String defaultBaseUrl;
    private final String defaultModel;
    private final String serverApiKey;
    private final HttpClient httpClient;

    public EqAiPolicyServiceImpl(
            ObjectMapper objectMapper,
            @Value("${eqai.policy.base-url:https://api.deepseek.com/v1}") String defaultBaseUrl,
            @Value("${eqai.policy.model:deepseek-chat}") String defaultModel,
            @Value("${eqai.policy.api-key:}") String policyApiKey,
            @Value("${ai.api-key:}") String aiApiKey) {
        this.objectMapper = objectMapper;
        this.defaultBaseUrl = trim(defaultBaseUrl, "https://api.deepseek.com/v1");
        this.defaultModel = trim(defaultModel, "deepseek-chat");
        this.serverApiKey = firstNonBlank(policyApiKey, aiApiKey);
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override
    public Map<String, Object> ask(EqAiPolicyRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("请求不能为空");
        }
        String question = trim(request.getQuestion(), "");
        if (question.isEmpty()) {
            throw new IllegalArgumentException("请输入制度问题");
        }
        if (question.length() > MAX_QUESTION_LEN) {
            question = question.substring(0, MAX_QUESTION_LEN);
        }
        String key = firstNonBlank(request.getApiKey(), serverApiKey);
        if (key.isEmpty()) {
            throw new IllegalStateException("未配置 API Key：请点击上方「设置 API Key」填写你的 DeepSeek Key（仅保存在本机浏览器）");
        }
        if (key.length() > 256) {
            throw new IllegalArgumentException("API Key 长度异常，请检查后重试");
        }
        String baseUrl = firstNonBlank(request.getBaseUrl(), defaultBaseUrl);
        String endpoint = buildEndpoint(baseUrl);
        String model = firstNonBlank(request.getModel(), defaultModel);
        List<Map<String, String>> messages = buildMessages(question, request.getHistory());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("messages", messages);
        payload.put("temperature", 0.2);
        payload.put("max_tokens", MAX_TOKENS);
        payload.put("stream", false);

        String bodyJson;
        try {
            bodyJson = objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalStateException("构造模型请求失败，请稍后重试");
        }

        HttpRequest httpRequest;
        try {
            httpRequest = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(CALL_TIMEOUT)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer " + key)
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson, StandardCharsets.UTF_8))
                    .build();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("API 地址格式不正确，请检查高级选项中的 API 地址");
        }

        long started = System.currentTimeMillis();
        HttpResponse<String> response;
        try {
            response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw new IllegalStateException("调用模型服务超时，请稍后重试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("请求被中断，请重新提问");
        } catch (IOException e) {
            throw new IllegalStateException("无法连接模型服务，请检查网络或高级选项中的 API 地址");
        }

        int status = response.statusCode();
        String responseBody = response.body() == null ? "" : response.body();
        if (status < 200 || status >= 300) {
            String friendly = mapHttpError(status, responseBody, key);
            log.warn("[EqAiPolicy] upstream error status={} model={} elapsedMs={}", status, model, System.currentTimeMillis() - started);
            throw new IllegalStateException(friendly);
        }

        String answer;
        String actualModel = model;
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            answer = contentNode.isTextual() ? contentNode.asText("").trim() : "";
            String returnedModel = root.path("model").asText("");
            if (!returnedModel.isEmpty()) {
                actualModel = returnedModel;
            }
        } catch (Exception e) {
            throw new IllegalStateException("模型返回格式异常，请稍后重试");
        }
        if (answer.isEmpty()) {
            throw new IllegalStateException("模型没有返回内容，请换个问法重试");
        }
        long elapsed = System.currentTimeMillis() - started;
        log.info("[EqAiPolicy] ok model={} elapsedMs={}", actualModel, elapsed);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("answer", answer);
        result.put("model", actualModel);
        result.put("elapsedMs", elapsed);
        result.put("source", "byok");
        return result;
    }

    /** 组装 system + 最近几轮历史 + 当前问题；历史仅允许 user / assistant 且做长度裁剪 */
    List<Map<String, String>> buildMessages(String question, List<EqAiPolicyRequest.ChatMessage> history) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(message("system", SYSTEM_PROMPT));
        if (history != null && !history.isEmpty()) {
            List<EqAiPolicyRequest.ChatMessage> valid = new ArrayList<>();
            for (EqAiPolicyRequest.ChatMessage h : history) {
                if (h == null) {
                    continue;
                }
                String role = trim(h.getRole(), "");
                String content = trim(h.getContent(), "");
                if (("user".equals(role) || "assistant".equals(role)) && !content.isEmpty()) {
                    valid.add(new EqAiPolicyRequest.ChatMessage(role, content));
                }
            }
            int from = Math.max(0, valid.size() - MAX_HISTORY);
            for (int i = from; i < valid.size(); i++) {
                EqAiPolicyRequest.ChatMessage h = valid.get(i);
                String content = h.getContent();
                if (content.length() > MAX_HISTORY_CONTENT) {
                    content = content.substring(0, MAX_HISTORY_CONTENT);
                }
                messages.add(message(h.getRole(), content));
            }
        }
        messages.add(message("user", question));
        return messages;
    }

    /** 规范化 API 地址并补全 /chat/completions 路径 */
    static String buildEndpoint(String baseUrl) {
        String b = trim(baseUrl, "https://api.deepseek.com/v1");
        while (b.endsWith("/")) {
            b = b.substring(0, b.length() - 1);
        }
        if (!(b.startsWith("https://") || b.startsWith("http://"))) {
            throw new IllegalArgumentException("API 地址需以 https:// 或 http:// 开头");
        }
        if (b.endsWith("/chat/completions")) {
            return b;
        }
        return b + "/chat/completions";
    }

    /** 上游 HTTP 状态码 → 面向用户的中文提示（附带脱敏后的上游说明） */
    static String mapHttpError(int status, String responseBody, String key) {
        String detail = "";
        if (responseBody != null && !responseBody.isBlank()) {
            try {
                JsonNode root = new com.fasterxml.jackson.databind.ObjectMapper().readTree(responseBody);
                detail = root.path("error").path("message").asText("");
                if (detail.isEmpty()) {
                    detail = root.path("message").asText("");
                }
            } catch (Exception ignored) {
                detail = "";
            }
        }
        detail = sanitize(detail, key);
        if (detail.length() > 140) {
            detail = detail.substring(0, 140) + "…";
        }
        String suffix = detail.isEmpty() ? "" : "（" + detail + "）";
        return switch (status) {
            case 400 -> "请求被模型服务拒绝，请检查模型名称或问题内容" + suffix;
            case 401, 403 -> "API Key 无效或无权限（HTTP " + status + "），请检查后重新填写";
            case 402 -> "账户余额不足或额度已用尽（HTTP 402），请充值或更换 API Key";
            case 404 -> "API 地址或模型名称不正确（HTTP 404），请检查高级选项";
            case 429 -> "请求过于频繁或额度受限（HTTP 429），请稍后重试";
            default -> status >= 500
                    ? "模型服务暂时不可用（HTTP " + status + "），请稍后重试"
                    : "模型服务返回异常（HTTP " + status + "）" + suffix;
        };
    }

    private static String sanitize(String text, String key) {
        if (text == null) {
            return "";
        }
        String s = text.replaceAll("[\\r\\n\\t]+", " ").trim();
        if (key != null && !key.isEmpty()) {
            s = s.replace(key, "***");
        }
        return s;
    }

    private static Map<String, String> message(String role, String content) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("role", role);
        m.put("content", content);
        return m;
    }

    private static String trim(String value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String v = value.trim();
        return v.isEmpty() ? fallback : v;
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.trim().isEmpty()) {
            return a.trim();
        }
        return b == null ? "" : b.trim();
    }
}