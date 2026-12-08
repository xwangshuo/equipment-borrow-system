package org.jeecg.modules.eqai.controller;

import org.apache.shiro.SecurityUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.eqai.service.IEqAiService;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    private IEqAiService eqAiService;

    /**
     * 智能问答：意图识别 + 实时数据 + 规则知识库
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
        Result<Map<String, Object>> result = Result.OK(eqAiService.ask(question, user));
        return result;
    }
}
