package org.jeecg.modules.eqapply.task;

import org.jeecg.modules.eqapply.service.IEqApplyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * 每天 08:00 扫描已借出且超过结束时间的申请，置为已超期并生成提醒。
 *
 * 启动补偿：应用启动时补跑一次。原实现只在 08:00 触发，如果当天 8 点前没开机、
 * 或应用 8:01 才启动，超期数据要等到次日才更新，页面上的“已超期”就是错的。
 * markOverdue 的通知存在性检查保证重复执行不会产生重复提醒，补跑是幂等的。
 *
 * 说明：当前为单实例部署；若后续改为集群，需要给任务加分布式锁或改由 quartz 统一调度。
 */
@Slf4j
@Component
public class EqOverdueJob implements ApplicationRunner {

    @Autowired
    private IEqApplyService eqApplyService;

    @Scheduled(cron = "0 0 8 * * ?")
    public void scanOverdue() {
        try {
            int marked = eqApplyService.markOverdue();
            log.info("[设备借用] 定时超期扫描完成，标记 {} 条", marked);
        } catch (Exception e) {
            log.error("[设备借用] 定时超期扫描失败", e);
        }
    }

    /**
     * 启动补跑：不依赖“刚好在 08:00 运行”，任何时间启动超期状态都是最新的。
     * 失败只记日志，不影响应用启动。
     */
    @Override
    public void run(ApplicationArguments args) {
        try {
            int marked = eqApplyService.markOverdue();
            log.info("[设备借用] 启动补偿扫描完成，标记超期 {} 条", marked);
        } catch (Exception e) {
            log.warn("[设备借用] 启动补偿扫描失败（不影响启动，将在 08:00 定时任务重试）", e);
        }
    }
}
