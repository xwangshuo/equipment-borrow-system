package org.jeecg.modules.eqapply.task;

import org.jeecg.modules.eqapply.service.IEqApplyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * 到期前提醒：每天 08:30 扫描「已借出且 24 小时内到期」的申请，给申请人发一条提醒。
 *
 * 启动补偿：和超期扫描一样，应用启动时补跑一次。remindDueSoon 用「同一条单、同一结束时间只提醒一次」
 * 判重，补跑与定时任务重复执行都不会产生重复通知；续借修改结束时间后会重新提醒。
 *
 * 说明：当前为单实例部署；集群部署时需要改为分布式锁或 quartz 统一调度。
 */
@Slf4j
@Component
public class EqDueRemindJob implements ApplicationRunner {

    @Autowired
    private IEqApplyService eqApplyService;

    @Scheduled(cron = "0 30 8 * * ?")
    public void remindDueSoon() {
        try {
            int sent = eqApplyService.remindDueSoon();
            log.info("[设备借用] 定时到期提醒完成，发送 {} 条", sent);
        } catch (Exception e) {
            log.error("[设备借用] 定时到期提醒失败", e);
        }
    }

    /**
     * 启动补跑：不依赖刚好在 08:30 运行。失败只记日志，不影响应用启动。
     */
    @Override
    public void run(ApplicationArguments args) {
        try {
            int sent = eqApplyService.remindDueSoon();
            log.info("[设备借用] 启动补偿到期提醒完成，发送 {} 条", sent);
        } catch (Exception e) {
            log.warn("[设备借用] 启动补偿到期提醒失败（不影响启动，将在 08:30 定时任务重试）", e);
        }
    }
}