package com.ben.dagscheduler.proxy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.spi.ExecutionStatus;
import com.ben.dagscheduler.annotation.RemoteExecutor;

/**
 * 远程执行器代理测试
 * 
 * @author Ben
 */
@DisplayName("RemoteExecutorProxy Tests")
class RemoteExecutorProxyTest {
    
    @Test
    @DisplayName("应使用默认类型")
    void testDefaultType() {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy();
        
        assertEquals("remote", proxy.getType());
    }
    
    @Test
    @DisplayName("应使用自定义类型")
    void testCustomType() {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy("http://test.com", "custom");
        
        assertEquals("custom", proxy.getType());
    }
    
    @Test
    @DisplayName("应返回正确的名称")
    void testGetName() {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy("http://test.com", "test");
        
        assertEquals("Remote Executor: test", proxy.getName());
    }
    
    @Test
    @DisplayName("应返回描述")
    void testGetDescription() {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy("http://test.com", "test");
        
        assertTrue(proxy.getDescription().contains("http://test.com"));
    }
    
    @Test
    @DisplayName("应在未配置 URL 时返回失败")
    void testExecuteWithoutUrl() throws Exception {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy();
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test", new HashMap<>()
        );
        
        NodeExecutionResult result = proxy.execute(context);
        
        assertTrue(result.isFailed());
        assertTrue(result.getErrorMessage().contains("not configured"));
    }
    
    @Test
    @DisplayName("应执行远程调用")
    void testExecuteRemoteCall() throws Exception {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy("http://test.com", "test");
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test", new HashMap<>()
        );
        
        NodeExecutionResult result = proxy.execute(context);
        
        assertTrue(result.isSuccess());
        assertEquals("node-1", result.getNodeId());
        assertNotNull(result.getOutput("remoteUrl"));
        assertEquals("http://test.com", result.getOutput("remoteUrl"));
    }
    
    @Test
    @DisplayName("应检查可用性")
    void testIsAvailable() {
        RemoteExecutorProxy proxy1 = new RemoteExecutorProxy();
        RemoteExecutorProxy proxy2 = new RemoteExecutorProxy("http://test.com", "test");
        
        assertFalse(proxy1.isAvailable());
        assertTrue(proxy2.isAvailable());
    }
    
    @Test
    @DisplayName("应设置和获取远程 URL")
    void testSetRemoteUrl() {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy();
        
        proxy.setRemoteUrl("http://new-url.com");
        
        assertEquals("http://new-url.com", proxy.getRemoteUrl());
    }
    
    @Test
    @DisplayName("应设置和获取超时时间")
    void testSetTimeoutMs() {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy();
        
        proxy.setTimeoutMs(60000);
        
        assertEquals(60000, proxy.getTimeoutMs());
    }
    
    @Test
    @DisplayName("应设置和获取重试次数")
    void testSetRetries() {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy();
        
        proxy.setRetries(5);
        
        assertEquals(5, proxy.getRetries());
    }
    
    @Test
    @DisplayName("应设置和获取认证令牌")
    void testSetAuthToken() {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy();
        
        proxy.setAuthToken("token123");
        
        assertEquals("token123", proxy.getAuthToken());
    }
    
    @Test
    @DisplayName("应设置和获取执行器类型")
    void testSetExecutorType() {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy();
        
        proxy.setExecutorType("custom-type");
        
        assertEquals("custom-type", proxy.getType());
    }
    
    @Test
    @DisplayName("应从注解初始化")
    void testInitFromAnnotation() {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy();
        
        RemoteExecutor annotation = new RemoteExecutor() {
            @Override
            public String url() {
                return "http://annotated.com";
            }
            
            @Override
            public long timeout() {
                return 45000;
            }
            
            @Override
            public int retries() {
                return 5;
            }
            
            @Override
            public String authToken() {
                return "annotated-token";
            }
            
            @Override
            public Class<? extends java.lang.annotation.Annotation> annotationType() {
                return RemoteExecutor.class;
            }
        };
        
        proxy.initFromAnnotation(annotation);
        
        assertEquals("http://annotated.com", proxy.getRemoteUrl());
        assertEquals(45000, proxy.getTimeoutMs());
        assertEquals(5, proxy.getRetries());
        assertEquals("annotated-token", proxy.getAuthToken());
    }
    
    @Test
    @DisplayName("应处理执行输入")
    void testExecuteWithInputs() throws Exception {
        RemoteExecutorProxy proxy = new RemoteExecutorProxy("http://test.com", "test");
        
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("param1", "value1");
        inputs.put("param2", 123);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test", inputs
        );
        
        NodeExecutionResult result = proxy.execute(context);
        
        assertTrue(result.isSuccess());
        
        @SuppressWarnings("unchecked")
        Map<String, Object> requestData = (Map<String, Object>) result.getOutput("requestData");
        assertNotNull(requestData);
        assertEquals("node-1", requestData.get("nodeId"));
        assertEquals("value1", ((Map<String, Object>) requestData.get("inputs")).get("param1"));
    }
    
    @Test
    @DisplayName("应生成堆栈跟踪字符串")
    void testGetStackTrace() {
        Exception ex = new RuntimeException("Test exception");
        String stackTrace = RemoteExecutorProxy.getStackTrace(ex);
        
        assertNotNull(stackTrace);
        assertTrue(stackTrace.contains("RuntimeException"));
        assertTrue(stackTrace.contains("Test exception"));
    }
    
    @Test
    @DisplayName("应处理 null 异常")
    void testGetStackTraceNull() {
        String stackTrace = RemoteExecutorProxy.getStackTrace(null);
        
        assertNull(stackTrace);
    }
}
