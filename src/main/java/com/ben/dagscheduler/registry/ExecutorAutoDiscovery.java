package com.ben.dagscheduler.registry;

import java.util.List;
import java.util.Arrays;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.annotation.NodeComponent;

/**
 * 执行器自动发现
 * 
 * 在 Spring 容器启动后自动扫描并注册所有标记为 @NodeComponent 的执行器
 * 支持多类型注册，一个执行器可以注册多个类型标识
 * 
 * @author Ben
 * @since 0.1.0
 */
@Service
public class ExecutorAutoDiscovery {
    
    private static final Logger logger = LoggerFactory.getLogger(ExecutorAutoDiscovery.class);
    
    private final ExecutorRegistry registry;
    
    /**
     * 构造器
     * 
     * @param registry 执行器注册中心
     */
    @Autowired
    public ExecutorAutoDiscovery(ExecutorRegistry registry) {
        this.registry = registry;
    }
    
    /**
     * 注册执行器
     * 
     * 通过 Spring 依赖注入自动获取所有 NodeExecutor 实例并注册
     * 支持多类型注解，一个执行器可以注册到多个类型下
     * 
     * @param executors 执行器列表
     */
    @Autowired
    public void registerExecutors(List<NodeExecutor> executors) {
        if (executors == null || executors.isEmpty()) {
            logger.info("No NodeExecutor instances found");
            return;
        }
        
        logger.info("Found {} NodeExecutor instance(s)", executors.size());
        
        int registeredCount = 0;
        
        for (NodeExecutor executor : executors) {
            // 检查是否有 @NodeComponent 注解
            NodeComponent annotation = executor.getClass().getAnnotation(NodeComponent.class);
            
            if (annotation != null) {
                // 检查是否启用
                if (!annotation.enabled()) {
                    logger.info("Skipping disabled executor: {} (type: {})", 
                               executor.getClass().getSimpleName(), 
                               getPrimaryType(annotation, executor.getType()));
                    continue;
                }
                
                // 获取所有类型标识（支持多类型）
                String[] types = getExecutorTypes(annotation, executor.getType());
                
                // 注册到所有类型
                for (String type : types) {
                    String registrationKey = type;
                    
                    // 检查是否已注册
                    if (registry.getExecutorInfos().containsKey(registrationKey)) {
                        logger.warn("Executor type '{}' already registered, skipping duplicate registration for {}", 
                                   type, executor.getClass().getSimpleName());
                        continue;
                    }
                    
                    logger.info("Auto-registering executor: {} (type: {}, name: {})", 
                               executor.getClass().getSimpleName(),
                               type,
                               annotation.name().isEmpty() ? executor.getName() : annotation.name());
                    
                    try {
                        // 初始化执行器（只在第一次注册时）
                        if (registeredCount == 0 || !registry.getExecutorInfos().containsKey(types[0])) {
                            executor.init();
                        }
                        
                        // 注册到注册中心
                        registry.register(executor, registrationKey);
                        registeredCount++;
                        
                    } catch (Exception e) {
                        logger.error("Failed to initialize/register executor {} for type '{}': {}", 
                                   executor.getClass().getSimpleName(), type, e.getMessage(), e);
                    }
                }
                
            } else {
                // 没有注解，尝试直接注册
                logger.info("Registering executor without @NodeComponent: {} (type: {})", 
                           executor.getClass().getSimpleName(), executor.getType());
                
                try {
                    executor.init();
                    registry.register(executor);
                    registeredCount++;
                } catch (Exception e) {
                    logger.error("Failed to initialize/register executor: {}", 
                               executor.getClass().getSimpleName(), e);
                }
            }
        }
        
        logger.info("Executor auto-discovery completed. Total registered: {}", registry.size());
    }
    
    /**
     * 获取执行器的类型标识数组
     * 
     * 优先级：types[] > value() > defaultType
     * 
     * @param annotation 注解
     * @param defaultType 默认类型（从 getType() 获取）
     * @return 类型标识数组
     */
    private String[] getExecutorTypes(NodeComponent annotation, String defaultType) {
        String[] types = annotation.types();
        String value = annotation.value();
        
        // 如果 types() 已设置且非空，使用 types[]（多类型模式）
        if (types != null && types.length > 0) {
            return types;
        }
        
        // 如果 value() 已设置，使用 value()（单类型模式，向后兼容）
        if (value != null && !value.isEmpty()) {
            return new String[]{value};
        }
        
        // 否则使用默认类型
        return new String[]{defaultType};
    }
    
    /**
     * 获取主要类型（用于日志显示）
     */
    private String getPrimaryType(NodeComponent annotation, String defaultType) {
        String[] types = annotation.types();
        String value = annotation.value();
        
        if (types != null && types.length > 0) {
            return types[0];
        }
        if (value != null && !value.isEmpty()) {
            return value;
        }
        return defaultType;
    }
    
    /**
     * 应用启动完成后的回调
     * 
     * 在所有 Bean 初始化完成后执行
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        logger.info("Executor registry status: {} executors registered", registry.size());
        
        if (logger.isDebugEnabled()) {
            registry.getRegisteredTypes().forEach(type -> {
                ExecutorRegistry.ExecutorInfo info = registry.getExecutorInfos().get(type);
                logger.debug("  - {}: {}", type, info != null ? info.getClassName() : "unknown");
            });
        }
    }
}
