package com.ben.dagscheduler.registry;

import java.util.List;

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
        
        for (NodeExecutor executor : executors) {
            // 检查是否有 @NodeComponent 注解
            NodeComponent annotation = executor.getClass().getAnnotation(NodeComponent.class);
            
            if (annotation != null) {
                // 检查是否启用
                if (!annotation.enabled()) {
                    logger.info("Skipping disabled executor: {} (type: {})", 
                               executor.getClass().getSimpleName(), annotation.value());
                    continue;
                }
                
                // 验证类型匹配
                String annotatedType = annotation.value();
                String executorType = executor.getType();
                
                if (!annotatedType.equals(executorType)) {
                    logger.warn("Type mismatch for executor {}: annotation='{}', getType()='{}'", 
                               executor.getClass().getSimpleName(), annotatedType, executorType);
                }
                
                logger.info("Auto-registering executor: {} (type: {}, name: {})", 
                           executor.getClass().getSimpleName(),
                           annotation.value(),
                           annotation.name().isEmpty() ? executor.getName() : annotation.name());
            }
            
            try {
                // 初始化执行器
                executor.init();
                
                // 注册到注册中心
                registry.register(executor);
                
            } catch (Exception e) {
                logger.error("Failed to initialize/register executor: {}", 
                           executor.getClass().getSimpleName(), e);
            }
        }
        
        logger.info("Executor auto-discovery completed. Total registered: {}", registry.size());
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
