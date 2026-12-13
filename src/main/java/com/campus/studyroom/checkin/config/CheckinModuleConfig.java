package com.campus.studyroom.checkin.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * 签到模块配置。
 * <p>
 * <ul>
 *   <li>打开定时任务（超时 / 爽约扫描需要），注解放在本模块，避免动公共启动类</li>
 *   <li>提供 {@link Clock}，业务代码统一用它取当前时间，测试里可固定时间</li>
 * </ul>
 */
@Configuration
@EnableScheduling
public class CheckinModuleConfig {

    @Bean
    @ConditionalOnMissingBean(Clock.class)
    public Clock systemClock() {
        return Clock.systemDefaultZone();
    }
}