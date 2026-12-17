package org.jeecg.modules.eqai.controller;

import org.apache.shiro.SecurityUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqai.dto.EqAiPolicyRequest;
import org.jeecg.modules.eqai.service.IEqAiPolicyService;
import org.jeecg.modules.eqai.service.IEqAiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * @Description: 实验室智能助手入口
 */
@RestController
@RequestMapping("/eqai/eqAi")
public class EqAiController {

    private static final Logger log = LoggerFactory.getLogger(EqAiController.class);

    @Autowired
    private IEqAiService eqAiService;

    @Autowired
    private IEqAiPolicyService eqAiPolicyService;

    /**
     * 智能问答：意图识别 + 实时数据 + 规则知识库；响应含 tool 调用轨迹与耗时
     */
    @PostMapping("/ask")
    public Result<Map<String, Object>> ask(@RequestBody Map<String, String> body) {
        LoginUser user = null;
        try {
            Object principal = SecurityUtils.getSubject().getPrincipal();
            if (principal instanceof LoginUser) {
                user = (LoginUser) principal;
            }
        } catch (Exception ignored) {
        }
        String question = body == null ? "" : body.get("question");
        return Result.OK(eqAiService.ask(question, user));
    }

    /**
     * 工具注册表：total + tools（name/label/description/intent/samples/readOnly）
     */
    @GetMapping("/tools")
    public Result<Map<String, Object>> tools() {
        return Result.OK(eqAiService.tools());
    }

    /**
     * 内置评测集：逐条调用真实 ask 对比意图，返回通过率、平均耗时与明细
     */
    @GetMapping("/eval")
    public Result<Map<String, Object>> eval() {
        return Result.OK(eqAiService.eval());
    }

    /**
     * 制度问答（自带 API Key）：直连 OpenAI 兼容模型服务（默认 DeepSeek）。
     * apiKey 仅本次请求使用，不落库、不写日志；未携带时可回退服务端默认 Key。
     */
    @PostMapping("/policy")
    public Result<Map<String, Object>> policy(@RequestBody EqAiPolicyRequest body) {
        try {
            return Result.OK(eqAiPolicyService.ask(body));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.warn("[EqAiPolicy] unexpected error: {}", e.getClass().getSimpleName());
            return Result.error("制度问答暂时不可用，请稍后重试或切换到「业务查询」");
        }
    }
}
