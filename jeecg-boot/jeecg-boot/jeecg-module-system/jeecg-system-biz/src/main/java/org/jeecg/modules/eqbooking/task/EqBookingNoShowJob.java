package org.jeecg.modules.eqbooking.task;

import org.jeecg.modules.eqbooking.service.IEqBookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * 每日 00:10 扫描“已通过但未签到、且已过结束时间”的场地预约，置为已爽约。
 *
 * 设计 3.3 把“爽约”列为预约的终态之一；原实现只有状态常量，没有任何写入方，
 * 预约过期后会一直停在“已通过”，统计里的爽约数永远是 0。
 * 启动补偿与超期扫描一致：应用启动时补跑一次，任务本身幂等。
 */
@Slf4j
@Component
public class EqBookingNoShowJob implements ApplicationRunner {

    @Autowired
    private IEqBookingService bookingService;

    @Scheduled(cron = "0 10 0 * * ?")
    public void scanNoShow() {
        try {
            int marked = bookingService.markNoShow();
            log.info("[场地预约] 定时爽约扫描完成，标记 {} 条", marked);
        } catch (Exception e) {
            log.error("[场地预约] 定时爽约扫描失败", e);
        }
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            int marked = bookingService.markNoShow();
            log.info("[场地预约] 启动补偿扫描完成，标记爽约 {} 条", marked);
        } catch (Exception e) {
            log.warn("[场地预约] 启动补偿扫描失败（不影响启动，将在 00:10 定时任务重试）", e);
        }
    }
}
