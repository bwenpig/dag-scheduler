package com.ben.dagscheduler.spi;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.HashMap;

/**
 * 节点执行结果
 * 
 * 封装节点执行后的结果信息，包括状态、输出数据、错误信息等
 * 
 * @author Ben
 * @since 0.1.0
 */
public class NodeExecutionResult {
    
    /**
     * 节点 ID
     */
    private final String nodeId;
    
    /**
     * 执行状态
     */
    private final ExecutionStatus status;
    
    /**
     * 输出数据
     */
    private final Map<String, Object> outputs;
    
    /**
     * 错误消息（如果执行失败）
     */
    private final String errorMessage;
    
    /**
     * 错误堆栈（如果执行失败）
     */
    private final String errorStack;
    
    /**
     * 开始时间
     */
    private final LocalDateTime startTime;
    
    /**
     * 结束时间
     */
    private final LocalDateTime endTime;
    
    /**
     * 执行耗时（毫秒）
     */
    private final long durationMs;
    
    /**
     * 构造器
     * 
     * @param nodeId 节点 ID
     * @param status 执行状态
     * @param outputs 输出数据
     * @param errorMessage 错误消息
     * @param errorStack 错误堆栈
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param durationMs 执行耗时
     */
    private NodeExecutionResult(String nodeId, ExecutionStatus status, 
                                 Map<String, Object> outputs, String errorMessage, 
                                 String errorStack, LocalDateTime startTime, 
                                 LocalDateTime endTime, long durationMs) {
        this.nodeId = nodeId;
        this.status = status;
        this.outputs = outputs != null ? new HashMap<>(outputs) : new HashMap<>();
        this.errorMessage = errorMessage;
        this.errorStack = errorStack;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMs = durationMs;
    }
    
    /**
     * 创建成功结果
     * 
     * @param nodeId 节点 ID
     * @param outputs 输出数据
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 执行结果
     */
    public static NodeExecutionResult success(String nodeId, Map<String, Object> outputs, 
                                               LocalDateTime startTime, LocalDateTime endTime) {
        long duration = endTime != null && startTime != null 
            ? java.time.Duration.between(startTime, endTime).toMillis() 
            : 0;
        return new NodeExecutionResult(nodeId, ExecutionStatus.SUCCESS, outputs, 
                                        null, null, startTime, endTime, duration);
    }
    
    /**
     * 创建失败结果
     * 
     * @param nodeId 节点 ID
     * @param errorMessage 错误消息
     * @param errorStack 错误堆栈
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 执行结果
     */
    public static NodeExecutionResult failed(String nodeId, String errorMessage, 
                                              String errorStack, LocalDateTime startTime, 
                                              LocalDateTime endTime) {
        long duration = endTime != null && startTime != null 
            ? java.time.Duration.between(startTime, endTime).toMillis() 
            : 0;
        return new NodeExecutionResult(nodeId, ExecutionStatus.FAILED, null, 
                                        errorMessage, errorStack, startTime, endTime, duration);
    }
    
    /**
     * 创建失败结果（从异常）
     * 
     * @param nodeId 节点 ID
     * @param exception 异常
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 执行结果
     */
    public static NodeExecutionResult failed(String nodeId, Throwable exception, 
                                              LocalDateTime startTime, LocalDateTime endTime) {
        return failed(nodeId, exception.getMessage(), getStackTrace(exception), startTime, endTime);
    }
    
    /**
     * 创建取消结果
     * 
     * @param nodeId 节点 ID
     * @return 执行结果
     */
    public static NodeExecutionResult cancelled(String nodeId) {
        LocalDateTime now = LocalDateTime.now();
        return new NodeExecutionResult(nodeId, ExecutionStatus.CANCELLED, null, 
                                        null, null, now, now, 0);
    }
    
    /**
     * 创建超时结果
     * 
     * @param nodeId 节点 ID
     * @param timeoutMs 超时时间
     * @return 执行结果
     */
    public static NodeExecutionResult timeout(String nodeId, long timeoutMs) {
        LocalDateTime now = LocalDateTime.now();
        return new NodeExecutionResult(nodeId, ExecutionStatus.TIMEOUT, null, 
                                        "Execution timeout after " + timeoutMs + "ms", 
                                        null, now, now, timeoutMs);
    }
    
    /**
     * 获取异常堆栈
     */
    public static String getStackTrace(Throwable t) {
        if (t == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(t.getClass().getName()).append(": ").append(t.getMessage()).append("\n");
        for (StackTraceElement element : t.getStackTrace()) {
            sb.append("\tat ").append(element.toString()).append("\n");
        }
        return sb.toString();
    }
    
    /**
     * 获取节点 ID
     */
    public String getNodeId() {
        return nodeId;
    }
    
    /**
     * 获取执行状态
     */
    public ExecutionStatus getStatus() {
        return status;
    }
    
    /**
     * 获取输出数据
     */
    public Map<String, Object> getOutputs() {
        return new HashMap<>(outputs);
    }
    
    /**
     * 获取特定输出
     * 
     * @param key 输出键
     * @return 输出值
     */
    public Object getOutput(String key) {
        return outputs.get(key);
    }
    
    /**
     * 获取错误消息
     */
    public String getErrorMessage() {
        return errorMessage;
    }
    
    /**
     * 获取错误堆栈
     */
    public String getErrorStack() {
        return errorStack;
    }
    
    /**
     * 获取开始时间
     */
    public LocalDateTime getStartTime() {
        return startTime;
    }
    
    /**
     * 获取结束时间
     */
    public LocalDateTime getEndTime() {
        return endTime;
    }
    
    /**
     * 获取执行耗时
     * 
     * @return 耗时（毫秒）
     */
    public long getDurationMs() {
        return durationMs;
    }
    
    /**
     * 检查是否执行成功
     */
    public boolean isSuccess() {
        return status == ExecutionStatus.SUCCESS;
    }
    
    /**
     * 检查是否执行失败
     */
    public boolean isFailed() {
        return status == ExecutionStatus.FAILED;
    }
}
