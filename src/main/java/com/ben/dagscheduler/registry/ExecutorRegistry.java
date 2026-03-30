package com.ben.dagscheduler.registry;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;
import java.util.Collections;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.ben.dagscheduler.spi.NodeExecutor;

/**
 * 执行器注册中心
 * 
 * 管理所有节点执行器的注册、注销和查询
 * 线程安全实现，支持并发访问
 * 
 * @author Ben
 * @since 0.1.0
 */
@Service
public class ExecutorRegistry {
    
    private static final Logger logger = LoggerFactory.getLogger(ExecutorRegistry.class);
    
    /**
     * 执行器注册表（线程安全）
     * key: 执行器类型
     * value: 执行器实例
     */
    private final Map<String, NodeExecutor> executors;
    
    /**
     * 执行器描述信息
     */
    private final Map<String, ExecutorInfo> executorInfos;
    
    /**
     * 构造器
     */
    public ExecutorRegistry() {
        this.executors = new ConcurrentHashMap<>();
        this.executorInfos = new ConcurrentHashMap<>();
    }
    
    /**
     * 注册执行器
     * 
     * @param executor 执行器实例
     * @throws IllegalArgumentException 如果类型已存在
     */
    public void register(NodeExecutor executor) {
        register(executor, executor.getType());
    }
    
    /**
     * 注册执行器（使用自定义类型键）
     * 
     * 支持一个执行器实例注册到多个类型键下
     * 
     * @param executor 执行器实例
     * @param typeKey 类型键
     * @throws IllegalArgumentException 如果类型已存在或参数无效
     */
    public void register(NodeExecutor executor, String typeKey) {
        if (executor == null) {
            throw new IllegalArgumentException("Executor cannot be null");
        }
        
        if (typeKey == null || typeKey.isEmpty()) {
            throw new IllegalArgumentException("Executor type key cannot be null or empty");
        }
        
        NodeExecutor existing = executors.putIfAbsent(typeKey, executor);
        if (existing != null) {
            logger.warn("Executor type '{}' already registered, skipping: {}", 
                       typeKey, executor.getClass().getName());
            return;
        }
        
        executorInfos.put(typeKey, new ExecutorInfo(
            typeKey,
            executor.getName(),
            executor.getDescription(),
            executor.getClass().getName(),
            true
        ));
        
        logger.info("Registered executor: {} (type: {})", 
                   executor.getClass().getSimpleName(), typeKey);
    }
    
    /**
     * 注销执行器
     * 
     * @param type 执行器类型
     * @return 被注销的执行器，不存在则返回 null
     */
    public NodeExecutor unregister(String type) {
        if (type == null || type.isEmpty()) {
            return null;
        }
        
        NodeExecutor removed = executors.remove(type);
        if (removed != null) {
            executorInfos.remove(type);
            logger.info("Unregistered executor: {}", type);
            
            try {
                removed.destroy();
            } catch (Exception e) {
                logger.error("Error destroying executor: {}", type, e);
            }
        }
        
        return removed;
    }
    
    /**
     * 获取执行器
     * 
     * @param type 执行器类型
     * @return 执行器实例，不存在则返回 null
     */
    public NodeExecutor getExecutor(String type) {
        if (type == null || type.isEmpty()) {
            return null;
        }
        return executors.get(type);
    }
    
    /**
     * 获取执行器（Optional）
     * 
     * @param type 执行器类型
     * @return Optional 包装的执行器
     */
    public Optional<NodeExecutor> getExecutorOptional(String type) {
        return Optional.ofNullable(getExecutor(type));
    }
    
    /**
     * 检查执行器是否存在
     * 
     * @param type 执行器类型
     * @return true 表示存在
     */
    public boolean hasExecutor(String type) {
        return executors.containsKey(type);
    }
    
    /**
     * 获取所有已注册的执行器类型
     * 
     * @return 类型集合（不可变）
     */
    public Set<String> getRegisteredTypes() {
        return Collections.unmodifiableSet(executors.keySet());
    }
    
    /**
     * 获取所有执行器信息
     * 
     * @return 执行器信息集合
     */
    public Map<String, ExecutorInfo> getExecutorInfos() {
        return Collections.unmodifiableMap(executorInfos);
    }
    
    /**
     * 获取已注册执行器数量
     * 
     * @return 数量
     */
    public int size() {
        return executors.size();
    }
    
    /**
     * 清空所有注册
     */
    public void clear() {
        executors.forEach((type, executor) -> {
            try {
                executor.destroy();
            } catch (Exception e) {
                logger.error("Error destroying executor: {}", type, e);
            }
        });
        executors.clear();
        executorInfos.clear();
        logger.info("Cleared all executors");
    }
    
    /**
     * 执行器信息
     */
    public static class ExecutorInfo {
        private final String type;
        private final String name;
        private final String description;
        private final String className;
        private final boolean enabled;
        
        public ExecutorInfo(String type, String name, String description, 
                           String className, boolean enabled) {
            this.type = type;
            this.name = name;
            this.description = description;
            this.className = className;
            this.enabled = enabled;
        }
        
        public String getType() {
            return type;
        }
        
        public String getName() {
            return name;
        }
        
        public String getDescription() {
            return description;
        }
        
        public String getClassName() {
            return className;
        }
        
        public boolean isEnabled() {
            return enabled;
        }
        
        @Override
        public String toString() {
            return String.format("ExecutorInfo{type='%s', name='%s', class='%s'}", 
                               type, name, className);
        }
    }
}
