package com.campus.studyroom.checkin.task;

import com.campus.studyroom.checkin.service.CheckinService;
import com.campus.studyroom.checkin.support.CheckinProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 超时 / 爽约定时扫描（D同学）。
 * <p>
 * 每 5 分钟跑一次（可用 studyroom.checkin.scan-interval-ms 调整）：
 * <ul>
 *   <li>开始时间过了宽限期还没签到 → 记爽约，释放预约</li>
 *   <li>结束时间过了宽限期还没签退 → 自动签退 + 记超时违规</li>
 * </ul>
 * 扫描本身是幂等的：同一预约同类型违规有唯一约束，重复跑不会产生重复记录。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CheckinScheduledTask {

    private final CheckinService checkinService;
    private final CheckinProperties properties;

    @Scheduled(initialDelayString = "${studyroom.checkin.scan-initial-delay-ms:60000}",
            fixedDelayString = "${studyroom.checkin.scan-interval-ms:300000}")
    public void scanViolations() {
        if (!properties.isScheduledEnabled()) {
            return;
        }
        try {
            int created = checkinService.scanViolations();
            if (created > 0) {
                log.info("签到扫描完成，新增违规 {} 条", created);
            }
        } catch (Exception e) {
            // 定时任务不能把异常抛到调度线程外，否则后续周期不再执行
            log.warn("签到扫描失败：{}", e.getMessage());
        }
    }
}
