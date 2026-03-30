package com.ben.dagscheduler.spi;

import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 节点执行上下文
 * 
 * 封装节点执行所需的所有上下文信息，包括输入参数、运行时数据等
 * 
 * @author Ben
 * @since 0.1.0
 */
public class NodeExecutionContext {
    
    /**
     * 节点 ID
     */
    private final String nodeId;
    
    /**
     * 节点名称
     */
    private final String nodeName;
    
    /**
     * 节点类型
     */
    private final String nodeType;
    
    /**
     * 输入参数
     */
    private final Map<String, Object> inputs;
    
    /**
     * 运行时共享数据（线程安全）
     */
    private final Map<String, Object> sharedData;
    
    /**
     * 执行超时时间（毫秒），0 表示无限制
     */
    private final long timeoutMs;
    
    /**
     * 构造器
     * 
     * @param nodeId 节点 ID
     * @param nodeName 节点名称
     * @param nodeType 节点类型
     * @param inputs 输入参数
     * @param timeoutMs 超时时间（毫秒）
     */
    public NodeExecutionContext(String nodeId, String nodeName, String nodeType, 
                                 Map<String, Object> inputs, long timeoutMs) {
        this.nodeId = nodeId;
        this.nodeName = nodeName;
        this.nodeType = nodeType;
        this.inputs = inputs != null ? new HashMap<>(inputs) : new HashMap<>();
        this.sharedData = new ConcurrentHashMap<>();
        this.timeoutMs = timeoutMs;
    }
    
    /**
     * 构造器（默认无超时）
     */
    public NodeExecutionContext(String nodeId, String nodeName, String nodeType, 
                                 Map<String, Object> inputs) {
        this(nodeId, nodeName, nodeType, inputs, 0);
    }
    
    /**
     * 获取节点 ID
     */
    public String getNodeId() {
        return nodeId;
    }
    
    /**
     * 获取节点名称
     */
    public String getNodeName() {
        return nodeName;
    }
    
    /**
     * 获取节点类型
     */
    public String getNodeType() {
        return nodeType;
    }
    
    /**
     * 获取输入参数
     */
    public Map<String, Object> getInputs() {
        return new HashMap<>(inputs);
    }
    
    /**
     * 获取特定输入参数
     * 
     * @param key 参数名
     * @return 参数值
     */
    public Object getInput(String key) {
        return inputs.get(key);
    }
    
    /**
     * 获取特定输入参数（带类型转换）
     * 
     * @param key 参数名
     * @param clazz 期望类型
     * @param <T> 类型参数
     * @return 参数值
     */
    @SuppressWarnings("unchecked")
    public <T> T getInput(String key, Class<T> clazz) {
        Object value = inputs.get(key);
        if (value != null && clazz.isInstance(value)) {
            return (T) value;
        }
        return null;
    }
    
    /**
     * 获取共享数据
     */
    public Map<String, Object> getSharedData() {
        return sharedData;
    }
    
    /**
     * 设置共享数据
     * 
     * @param key 键
     * @param value 值
     */
    public void setSharedData(String key, Object value) {
        sharedData.put(key, value);
    }
    
    /**
     * 获取共享数据
     * 
     * @param key 键
     * @return 值
     */
    public Object getSharedData(String key) {
        return sharedData.get(key);
    }
    
    /**
     * 获取超时时间
     * 
     * @return 超时时间（毫秒），0 表示无限制
     */
    public long getTimeoutMs() {
        return timeoutMs;
    }
    
    /**
     * 检查是否设置了超时
     */
    public boolean hasTimeout() {
        return timeoutMs > 0;
    }
}
