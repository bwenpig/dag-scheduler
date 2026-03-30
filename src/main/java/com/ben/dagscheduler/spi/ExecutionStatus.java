package com.ben.dagscheduler.spi;

/**
 * 节点执行状态枚举
 * 
 * @author Ben
 * @since 0.1.0
 */
public enum ExecutionStatus {
    
    /**
     * 等待执行
     */
    PENDING,
    
    /**
     * 正在执行
     */
    RUNNING,
    
    /**
     * 执行成功
     */
    SUCCESS,
    
    /**
     * 执行失败
     */
    FAILED,
    
    /**
     * 已取消
     */
    CANCELLED,
    
    /**
     * 超时
     */
    TIMEOUT
}
