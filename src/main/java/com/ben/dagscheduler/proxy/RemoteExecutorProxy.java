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
     * HTTP 客户端（线程安全）
     */
    private final HttpClient httpClient;
    
    /**
     * 远程服务 URL
     */
    @Value("${dag.executor.remote.url:}")
    private String remoteUrl;
    
    /**
     * 超时时间（毫秒）
     */
    @Value("${dag.executor.remote.timeout:30000}")
    private long timeoutMs;
    
    /**
     * 重试次数
     */
    @Value("${dag.executor.remote.max-retries:3}")
    private int maxRetries;
    
    /**
     * API Key 认证
     */
    @Value("${dag.executor.remote.api-key:}")
    private String apiKey;
    
    /**
     * 执行器类型
     */
    private String executorType = "remote";
    
    /**
     * 默认构造器
     */
    public RemoteExecutorProxy() {
        this.properties = null;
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
        
        // 先从配置初始化字段，再创建 HTTP 客户端
        this.timeoutMs = properties.getRemote().getTimeout();
        this.maxRetries = properties.getRemote().getMaxRetries();
        this.apiKey = properties.getRemote().getApiKey();
        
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
        // 可以通过系统属性调整：jdk.httpclient.maxConnections
        return HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(timeoutMs))
            .build();
    }
    
    /**
     * 从注解初始化
     * 
     * @param annotation 远程执行器注解
     */
    public void initFromAnnotation(RemoteExecutor annotation) {
        this.remoteUrl = annotation.url();
        this.timeoutMs = annotation.timeout();
        this.maxRetries = annotation.retries();
        if (annotation.authToken() != null && !annotation.authToken().isEmpty()) {
            this.apiKey = annotation.authToken();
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
                        "Remote call timeout after " + timeoutMs + "ms",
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
        
        // 构建 JSON 请求体
        String jsonBody = objectMapperWriteValueAsString(requestData);
        
        // 创建 HTTP 请求
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
            .uri(URI.create(remoteUrl))
            .timeout(Duration.ofMillis(timeoutMs))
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
                Map<String, Object> outputs = parseResponse(responseBody);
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
    
    /**
     * 简单的 JSON 序列化（避免额外依赖）
     */
    private String objectMapperWriteValueAsString(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escapeJson(entry.getKey())).append("\":");
            sb.append(escapeJsonValue(entry.getValue()));
        }
        sb.append("}");
        return sb.toString();
    }
    
    /**
     * 简单的 JSON 值序列化
     */
    private String escapeJsonValue(Object value) {
        if (value == null) {
            return "null";
        } else if (value instanceof String) {
            return "\"" + escapeJson(value.toString()) + "\"";
        } else if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        } else if (value instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) value;
            return objectMapperWriteValueAsString(map);
        } else {
            return "\"" + escapeJson(value.toString()) + "\"";
        }
    }
    
    /**
     * 转义 JSON 字符串
     */
    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }
    
    /**
     * 解析响应 JSON
     */
    private Map<String, Object> parseResponse(String json) {
        // 简单的 JSON 解析（实际项目可使用 Jackson 或 Gson）
        Map<String, Object> result = new HashMap<>();
        result.put("rawResponse", json);
        return result;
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
    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }
    
    /**
     * 获取重试次数
     */
    public int getMaxRetries() {
        return maxRetries;
    }
    
    /**
     * 设置 API Key
     */
    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }
    
    /**
     * 获取 API Key
     */
    public String getApiKey() {
        return apiKey;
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
