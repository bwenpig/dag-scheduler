package com.ben.dagscheduler.proxy;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.HashMap;

import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.spi.ExecutionStatus;
import com.ben.dagscheduler.annotation.RemoteExecutor;

/**
 * 远程执行器代理
 * 
 * 代理远程执行器的调用，处理网络通信、重试、超时等
 * 
 * @author Ben
 * @since 0.1.0
 */
@Component
public class RemoteExecutorProxy implements NodeExecutor {
    
    private static final Logger logger = LoggerFactory.getLogger(RemoteExecutorProxy.class);
    
    /**
     * 远程服务 URL
     */
    private String remoteUrl;
    
    /**
     * 超时时间（毫秒）
     */
    private long timeoutMs;
    
    /**
     * 重试次数
     */
    private int retries;
    
    /**
     * 认证令牌
     */
    private String authToken;
    
    /**
     * 执行器类型
     */
    private String executorType;
    
    /**
     * 默认构造器
     */
    public RemoteExecutorProxy() {
        this.timeoutMs = 30000;
        this.retries = 3;
        this.executorType = "remote";
    }
    
    /**
     * 构造器
     * 
     * @param remoteUrl 远程服务 URL
     * @param executorType 执行器类型
     */
    public RemoteExecutorProxy(String remoteUrl, String executorType) {
        this();
        this.remoteUrl = remoteUrl;
        this.executorType = executorType;
    }
    
    /**
     * 从注解初始化
     * 
     * @param annotation 远程执行器注解
     */
    public void initFromAnnotation(RemoteExecutor annotation) {
        this.remoteUrl = annotation.url();
        this.timeoutMs = annotation.timeout();
        this.retries = annotation.retries();
        this.authToken = annotation.authToken();
    }
    
    @Override
    public String getType() {
        return executorType != null ? executorType : "remote";
    }
    
    @Override
    public String getName() {
        return "Remote Executor: " + getType();
    }
    
    @Override
    public String getDescription() {
        return "Remote executor proxy for " + remoteUrl;
    }
    
    @Override
    public NodeExecutionResult execute(NodeExecutionContext context) throws Exception {
        if (remoteUrl == null || remoteUrl.isEmpty()) {
            return NodeExecutionResult.failed(
                context.getNodeId(),
                "Remote URL not configured",
                null,
                LocalDateTime.now(),
                LocalDateTime.now()
            );
        }
        
        int attempt = 0;
        Exception lastException = null;
        
        while (attempt <= retries) {
            try {
                attempt++;
                logger.debug("Executing remote node {} (attempt {}/{})", 
                           context.getNodeId(), attempt, retries + 1);
                
                // 执行远程调用
                return executeRemoteCall(context);
                
            } catch (Exception e) {
                lastException = e;
                logger.warn("Remote execution failed (attempt {}/{}): {}", 
                          attempt, retries + 1, e.getMessage());
                
                if (attempt > retries) {
                    break;
                }
                
                // 重试前等待
                try {
                    Thread.sleep(1000 * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        
        return NodeExecutionResult.failed(
            context.getNodeId(),
            lastException != null ? lastException.getMessage() : "Remote execution failed after " + (retries + 1) + " attempts",
            lastException != null ? getStackTrace(lastException) : null,
            LocalDateTime.now(),
            LocalDateTime.now()
        );
    }
    
    /**
     * 执行远程调用
     * 
     * @param context 执行上下文
     * @return 执行结果
     * @throws Exception 执行异常
     */
    protected NodeExecutionResult executeRemoteCall(NodeExecutionContext context) throws Exception {
        // 模拟远程调用（实际实现会使用 HTTP 客户端调用远程服务）
        logger.info("Remote call to {}: node={}", remoteUrl, context.getNodeId());
        
        // 创建请求数据
        Map<String, Object> requestData = new HashMap<>();
        requestData.put("nodeId", context.getNodeId());
        requestData.put("nodeName", context.getNodeName());
        requestData.put("nodeType", context.getNodeType());
        requestData.put("inputs", context.getInputs());
        
        // 模拟远程执行成功
        Map<String, Object> outputs = new HashMap<>();
        outputs.put("remoteUrl", remoteUrl);
        outputs.put("executedAt", LocalDateTime.now().toString());
        outputs.put("requestData", requestData);
        
        return NodeExecutionResult.success(
            context.getNodeId(),
            outputs,
            LocalDateTime.now(),
            LocalDateTime.now()
        );
    }
    
    @Override
    public boolean isAvailable() {
        return remoteUrl != null && !remoteUrl.isEmpty();
    }
    
    /**
     * 设置远程 URL
     */
    public void setRemoteUrl(String remoteUrl) {
        this.remoteUrl = remoteUrl;
    }
    
    /**
     * 获取远程 URL
     */
    public String getRemoteUrl() {
        return remoteUrl;
    }
    
    /**
     * 设置超时时间
     */
    public void setTimeoutMs(long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }
    
    /**
     * 获取超时时间
     */
    public long getTimeoutMs() {
        return timeoutMs;
    }
    
    /**
     * 设置重试次数
     */
    public void setRetries(int retries) {
        this.retries = retries;
    }
    
    /**
     * 获取重试次数
     */
    public int getRetries() {
        return retries;
    }
    
    /**
     * 设置认证令牌
     */
    public void setAuthToken(String authToken) {
        this.authToken = authToken;
    }
    
    /**
     * 获取认证令牌
     */
    public String getAuthToken() {
        return authToken;
    }
    
    /**
     * 设置执行器类型
     */
    public void setExecutorType(String executorType) {
        this.executorType = executorType;
    }
    
    /**
     * 内部方法用于测试
     */
    static String getStackTrace(Throwable t) {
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
}
