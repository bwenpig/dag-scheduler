package com.ben.dagscheduler;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * DAG 调度引擎启动类
 */
@SpringBootApplication
public class DagSchedulerApplication {

    public static void main(String[] args) {
        SpringApplication.run(DagSchedulerApplication.class, args);
    }
}
