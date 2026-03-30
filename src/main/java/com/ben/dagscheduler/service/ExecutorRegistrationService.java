package com.ben.dagscheduler.service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.registry.ExecutorRegistry;

/**
 * 执行器注册服务
 * 
 * 提供运行时动态注册、注销、启用/禁用执行器的功能
 * 
 * @author Ben
 * @since 0.1.0
 */
@Service
public class ExecutorRegistrationService {
    
    private static final Logger logger = LoggerFactory.getLogger(ExecutorRegistrationService.class);
    
    private final ExecutorRegistry registry;
    
    /**
     * 已禁用的执行器类型（线程安全）
     */
    private final Map<String, Boolean> disabledExecutors;
    
    /**
     * 构造器
     * 
     * @param registry 执行器注册中心
     */
    @Autowired
    public ExecutorRegistrationService(ExecutorRegistry registry) {
        this.registry = registry;
        this.disabledExecutors = new ConcurrentHashMap<>();
    }
    
    /**
     * 动态注册执行器
     * 
     * @param executor 执行器实例
     * @return true 表示注册成功
     */
    public boolean registerExecutor(NodeExecutor executor) {
        if (executor == null) {
            logger.warn("Cannot register null executor");
            return false;
        }
        
        try {
            registry.register(executor);
            logger.info("Dynamically registered executor: {}", executor.getType());
            return true;
        } catch (Exception e) {
            logger.error("Failed to register executor: {}", executor.getType(), e);
            return false;
        }
    }
    
    /**
     * 动态注销执行器
     * 
     * @param type 执行器类型
     * @return true 表示注销成功
     */
    public boolean unregisterExecutor(String type) {
        if (type == null || type.isEmpty()) {
            logger.warn("Cannot unregister executor with null or empty type");
            return false;
        }
        
        if (!registry.hasExecutor(type)) {
            logger.warn("Cannot unregister non-existent executor: {}", type);
            return false;
        }
        
        try {
            registry.unregister(type);
            disabledExecutors.remove(type);
            logger.info("Dynamically unregistered executor: {}", type);
            return true;
        } catch (Exception e) {
            logger.error("Failed to unregister executor: {}", type, e);
            return false;
        }
    }
    
    /**
     * 禁用执行器
     * 
     * @param type 执行器类型
     * @return true 表示操作成功
     */
    public boolean disableExecutor(String type) {
        if (type == null || type.isEmpty()) {
            return false;
        }
        
        if (!registry.hasExecutor(type)) {
            logger.warn("Cannot disable non-existent executor: {}", type);
            return false;
        }
        
        disabledExecutors.put(type, true);
        logger.info("Disabled executor: {}", type);
        return true;
    }
    
    /**
     * 启用执行器
     * 
     * @param type 执行器类型
     * @return true 表示操作成功
     */
    public boolean enableExecutor(String type) {
        if (type == null || type.isEmpty()) {
            return false;
        }
        
        if (!registry.hasExecutor(type)) {
            logger.warn("Cannot enable non-existent executor: {}", type);
            return false;
        }
        
        disabledExecutors.remove(type);
        logger.info("Enabled executor: {}", type);
        return true;
    }
    
    /**
     * 检查执行器是否启用
     * 
     * @param type 执行器类型
     * @return true 表示启用
     */
    public boolean isExecutorEnabled(String type) {
        if (type == null || type.isEmpty()) {
            return false;
        }
        
        if (!registry.hasExecutor(type)) {
            return false;
        }
        
        return !disabledExecutors.containsKey(type);
    }
    
    /**
     * 获取执行器（检查启用状态）
     * 
     * @param type 执行器类型
     * @return 执行器实例，如果不存在或已禁用则返回 null
     */
    public NodeExecutor getExecutor(String type) {
        if (!isExecutorEnabled(type)) {
            return null;
        }
        return registry.getExecutor(type);
    }
    
    /**
     * 执行节点（检查启用状态）
     * 
     * @param type 执行器类型
     * @param context 执行上下文
     * @return 执行结果，如果执行器不可用则返回失败结果
     */
    public NodeExecutionResult executeNode(String type, NodeExecutionContext context) {
        if (!isExecutorEnabled(type)) {
            logger.warn("Executor is disabled: {}", type);
            return NodeExecutionResult.failed(
                context != null ? context.getNodeId() : "unknown",
                "Executor is disabled: " + type,
                null,
                java.time.LocalDateTime.now(),
                java.time.LocalDateTime.now()
            );
        }
        
        NodeExecutor executor = registry.getExecutor(type);
        if (executor == null) {
            logger.error("Executor not found: {}", type);
            return NodeExecutionResult.failed(
                context != null ? context.getNodeId() : "unknown",
                "Executor not found: " + type,
                null,
                java.time.LocalDateTime.now(),
                java.time.LocalDateTime.now()
            );
        }
        
        try {
            return executor.execute(context);
        } catch (Exception e) {
            logger.error("Executor execution failed: {}", type, e);
            return NodeExecutionResult.failed(
                context.getNodeId(),
                e,
                java.time.LocalDateTime.now(),
                java.time.LocalDateTime.now()
            );
        }
    }
    
    /**
     * 获取所有已禁用的执行器类型
     * 
     * @return 禁用类型集合
     */
    public Map<String, Boolean> getDisabledExecutors() {
        return new ConcurrentHashMap<>(disabledExecutors);
    }
    
    /**
     * 获取注册中心
     * 
     * @return 执行器注册中心
     */
    public ExecutorRegistry getRegistry() {
        return registry;
    }
}
