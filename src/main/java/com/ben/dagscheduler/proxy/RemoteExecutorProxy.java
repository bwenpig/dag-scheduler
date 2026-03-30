package com.ben.dagscheduler.proxy;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.annotation.RemoteExecutor;
import com.ben.dagscheduler.config.DagExecutorProperties;

/**
 * 远程执行器代理
 * 
 * 代理远程执行器的调用，处理网络通信、重试、超时、认证等
 * 
 * @author Ben
 * @since 0.1.0
 */
@Component
public class RemoteExecutorProxy implements NodeExecutor {
    
    private static final Logger logger = LoggerFactory.getLogger(RemoteExecutorProxy.class);
    
    /**
     * 配置属性
     */
    private final DagExecutorProperties properties;
    
    /**
     * 远程配置（统一使用配置类）
     */
    private DagExecutorProperties.RemoteProperties remoteConfig;
    
    /**
     * HTTP 客户端（线程安全）
     */
    private final HttpClient httpClient;
    
    /**
     * ObjectMapper 用于 JSON 序列化
     */
    @Autowired
    private ObjectMapper objectMapper;
    
    /**
     * 远程服务 URL
     */
    private String remoteUrl;
    
    /**
     * 执行器类型
     */
    private String executorType = "remote";
    
    /**
     * 默认构造器
     */
    public RemoteExecutorProxy() {
        this.properties = null;
        this.remoteConfig = new DagExecutorProperties.RemoteProperties();
        this.httpClient = HttpClient.newHttpClient();
    }
    
    /**
     * 带配置的构造器
     * 
     * @param properties 配置属性
     */
    @Autowired
    public RemoteExecutorProxy(DagExecutorProperties properties) {
        this.properties = properties;
        this.remoteConfig = properties.getRemote();
        this.remoteUrl = properties.getRemote().getUrl();
        
        this.httpClient = createHttpClient(properties.getRemote().getConnectionPoolSize());
    }
    
    /**
     * 构造器
     * 
     * @param remoteUrl 远程服务 URL
     * @param executorType 执行器类型
     */
    public RemoteExecutorProxy(String remoteUrl, String executorType) {
        this.properties = null;
        this.remoteConfig = null;
        this.httpClient = HttpClient.newHttpClient();
        this.remoteUrl = remoteUrl;
        this.executorType = executorType;
    }
    
    /**
     * 创建 HTTP 客户端
     * 
     * @param connectionPoolSize 连接池大小
     * @return HTTP 客户端
     */
    private HttpClient createHttpClient(int connectionPoolSize) {
        // Java 11+ HttpClient 默认支持连接池
        // 设置系统属性配置连接池大小
        System.setProperty("jdk.httpclient.maxConnections", String.valueOf(connectionPoolSize));
        
        long timeout = remoteConfig != null ? remoteConfig.getTimeout() : 30000L;
        return HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(timeout))
            .build();
    }
    
    /**
     * 从注解初始化
     * 
     * @param annotation 远程执行器注解
     */
    public void initFromAnnotation(RemoteExecutor annotation) {
        this.remoteUrl = annotation.url();
        if (remoteConfig == null) {
            this.remoteConfig = new DagExecutorProperties.RemoteProperties();
        }
        remoteConfig.setTimeout(annotation.timeout());
        remoteConfig.setMaxRetries(annotation.retries());
        if (annotation.authToken() != null && !annotation.authToken().isEmpty()) {
            remoteConfig.setApiKey(annotation.authToken());
        }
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
        
        LocalDateTime startTime = LocalDateTime.now();
        int attempt = 0;
        int maxRetries = remoteConfig != null ? remoteConfig.getMaxRetries() : 3;
        long timeout = remoteConfig != null ? remoteConfig.getTimeout() : 30000L;
        Exception lastException = null;
        
        while (attempt <= maxRetries) {
            try {
                attempt++;
                logger.debug("Executing remote node {} (attempt {}/{})", 
                           context.getNodeId(), attempt, maxRetries + 1);
                
                // 执行远程调用
                NodeExecutionResult result = executeRemoteCall(context);
                
                if (result.isSuccess()) {
                    return result;
                } else {
                    // 业务错误不重试
                    return result;
                }
                
            } catch (java.net.http.HttpTimeoutException e) {
                lastException = e;
                logger.warn("Remote execution timeout (attempt {}/{}): {}", 
                          attempt, maxRetries + 1, e.getMessage());
                
                if (attempt > maxRetries) {
                    return NodeExecutionResult.failed(
                        context.getNodeId(),
                        "Remote call timeout after " + timeout + "ms",
                        getStackTrace(e),
                        startTime,
                        LocalDateTime.now()
                    );
                }
                
            } catch (IOException e) {
                lastException = e;
                logger.warn("Remote execution network error (attempt {}/{}): {}", 
                          attempt, maxRetries + 1, e.getMessage());
                
                if (attempt > maxRetries) {
                    return NodeExecutionResult.failed(
                        context.getNodeId(),
                        "Network error: " + e.getMessage(),
                        getStackTrace(e),
                        startTime,
                        LocalDateTime.now()
                    );
                }
                
            } catch (Exception e) {
                lastException = e;
                logger.warn("Remote execution failed (attempt {}/{}): {}", 
                          attempt, maxRetries + 1, e.getMessage());
                
                if (attempt > maxRetries) {
                    break;
                }
            }
            
            // 重试前等待（指数退避）
            if (attempt <= maxRetries) {
                long delayMs = 1000L * attempt; // 1s, 2s, 3s...
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return NodeExecutionResult.failed(
                        context.getNodeId(),
                        "Execution interrupted",
                        getStackTrace(ie),
                        startTime,
                        LocalDateTime.now()
                    );
                }
            }
        }
        
        return NodeExecutionResult.failed(
            context.getNodeId(),
            lastException != null ? lastException.getMessage() : "Remote execution failed after " + (maxRetries + 1) + " attempts",
            lastException != null ? getStackTrace(lastException) : null,
            startTime,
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
        LocalDateTime startTime = LocalDateTime.now();
        logger.info("Remote call to {}: node={}", remoteUrl, context.getNodeId());
        
        // 创建请求数据
        Map<String, Object> requestData = new HashMap<>();
        requestData.put("nodeId", context.getNodeId());
        requestData.put("nodeName", context.getNodeName());
        requestData.put("nodeType", context.getNodeType());
        requestData.put("inputs", context.getInputs());
        
        // 构建 JSON 请求体（使用 Jackson）
        String jsonBody;
        try {
            jsonBody = objectMapper.writeValueAsString(requestData);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize request data", e);
        }
        
        // 创建 HTTP 请求
        long timeout = remoteConfig != null ? remoteConfig.getTimeout() : 30000L;
        String apiKey = remoteConfig != null ? remoteConfig.getApiKey() : null;
        
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
            .uri(URI.create(remoteUrl))
            .timeout(Duration.ofMillis(timeout))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody));
        
        // 添加 API Key 认证
        if (apiKey != null && !apiKey.isEmpty()) {
            requestBuilder.header("Authorization", "Bearer " + apiKey);
            requestBuilder.header("X-API-Key", apiKey);
        }
        
        HttpRequest request = requestBuilder.build();
        
        try {
            // 发送请求
            HttpResponse<String> response = httpClient.send(
                request, 
                HttpResponse.BodyHandlers.ofString()
            );
            
            int statusCode = response.statusCode();
            String responseBody = response.body();
            
            if (statusCode >= 200 && statusCode < 300) {
                // 成功响应
                Map<String, Object> outputs;
                try {
                    outputs = objectMapper.readValue(responseBody, Map.class);
                } catch (Exception e) {
                    outputs = new HashMap<>();
                    outputs.put("rawResponse", responseBody);
                }
                outputs.put("httpStatus", statusCode);
                outputs.put("remoteUrl", remoteUrl);
                outputs.put("executedAt", LocalDateTime.now().toString());
                
                logger.info("Remote call successful: status={}, nodeId={}", 
                          statusCode, context.getNodeId());
                
                return NodeExecutionResult.success(
                    context.getNodeId(),
                    outputs,
                    startTime,
                    LocalDateTime.now()
                );
            } else if (statusCode >= 500) {
                // 服务器错误，可以重试
                throw new RuntimeException("Server error: " + statusCode + " - " + responseBody);
            } else {
                // 客户端错误，不重试
                logger.error("Remote call failed with status {}: {}", statusCode, responseBody);
                return NodeExecutionResult.failed(
                    context.getNodeId(),
                    "HTTP " + statusCode + ": " + responseBody,
                    null,
                    startTime,
                    LocalDateTime.now()
                );
            }
            
        } catch (java.net.http.HttpTimeoutException e) {
            throw e; // 让上层处理超时
        } catch (IOException e) {
            throw new IOException("Failed to send remote request: " + e.getMessage(), e);
        }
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
     * 设置超时时间（代理到配置类）
     */
    public void setTimeoutMs(long timeoutMs) {
        remoteConfig.setTimeout(timeoutMs);
    }
    
    /**
     * 获取超时时间
     */
    public long getTimeoutMs() {
        return remoteConfig.getTimeout();
    }
    
    /**
     * 设置重试次数（代理到配置类）
     */
    public void setMaxRetries(int maxRetries) {
        remoteConfig.setMaxRetries(maxRetries);
    }
    
    /**
     * 获取重试次数
     */
    public int getMaxRetries() {
        return remoteConfig.getMaxRetries();
    }
    
    /**
     * 设置 API Key（代理到配置类）
     */
    public void setApiKey(String apiKey) {
        remoteConfig.setApiKey(apiKey);
    }
    
    /**
     * 获取 API Key
     */
    public String getApiKey() {
        return remoteConfig.getApiKey();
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
