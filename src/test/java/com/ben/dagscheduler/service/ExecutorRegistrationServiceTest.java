package com.ben.dagscheduler.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.HashMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.registry.ExecutorRegistry;

/**
 * 执行器注册服务测试
 * 
 * @author Ben
 */
@DisplayName("ExecutorRegistrationService Tests")
class ExecutorRegistrationServiceTest {
    
    private ExecutorRegistry registry;
    private ExecutorRegistrationService service;
    
    @BeforeEach
    void setUp() {
        registry = new ExecutorRegistry();
        service = new ExecutorRegistrationService(registry);
    }
    
    @Test
    @DisplayName("应成功注册执行器")
    void testRegisterExecutor() {
        NodeExecutor executor = createTestExecutor("test", "Test Executor");
        
        boolean result = service.registerExecutor(executor);
        
        assertTrue(result);
        assertTrue(registry.hasExecutor("test"));
    }
    
    @Test
    @DisplayName("应拒绝注册 null 执行器")
    void testRegisterNullExecutor() {
        boolean result = service.registerExecutor(null);
        
        assertFalse(result);
        assertEquals(0, registry.size());
    }
    
    @Test
    @DisplayName("应成功注销执行器")
    void testUnregisterExecutor() {
        NodeExecutor executor = createTestExecutor("test", "Test Executor");
        registry.register(executor);
        
        boolean result = service.unregisterExecutor("test");
        
        assertTrue(result);
        assertFalse(registry.hasExecutor("test"));
    }
    
    @Test
    @DisplayName("应拒绝注销空类型")
    void testUnregisterEmptyType() {
        boolean result = service.unregisterExecutor("");
        
        assertFalse(result);
    }
    
    @Test
    @DisplayName("应禁用执行器")
    void testDisableExecutor() {
        NodeExecutor executor = createTestExecutor("test", "Test Executor");
        registry.register(executor);
        
        boolean result = service.disableExecutor("test");
        
        assertTrue(result);
        assertFalse(service.isExecutorEnabled("test"));
    }
    
    @Test
    @DisplayName("应启用执行器")
    void testEnableExecutor() {
        NodeExecutor executor = createTestExecutor("test", "Test Executor");
        registry.register(executor);
        service.disableExecutor("test");
        
        boolean result = service.enableExecutor("test");
        
        assertTrue(result);
        assertTrue(service.isExecutorEnabled("test"));
    }
    
    @Test
    @DisplayName("应拒绝禁用不存在的执行器")
    void testDisableNonExistent() {
        boolean result = service.disableExecutor("non-existent");
        
        assertFalse(result);
    }
    
    @Test
    @DisplayName("应拒绝启用不存在的执行器")
    void testEnableNonExistent() {
        boolean result = service.enableExecutor("non-existent");
        
        assertFalse(result);
    }
    
    @Test
    @DisplayName("应返回 null 当获取已禁用的执行器")
    void testGetDisabledExecutor() {
        NodeExecutor executor = createTestExecutor("test", "Test Executor");
        registry.register(executor);
        service.disableExecutor("test");
        
        NodeExecutor result = service.getExecutor("test");
        
        assertNull(result);
    }
    
    @Test
    @DisplayName("应返回执行器当启用时")
    void testGetEnabledExecutor() {
        NodeExecutor executor = createTestExecutor("test", "Test Executor");
        registry.register(executor);
        
        NodeExecutor result = service.getExecutor("test");
        
        assertSame(executor, result);
    }
    
    @Test
    @DisplayName("应执行启用的执行器")
    void testExecuteEnabledNode() {
        NodeExecutor executor = createTestExecutor("test", "Test Executor");
        registry.register(executor);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test", new HashMap<>()
        );
        
        NodeExecutionResult result = service.executeNode("test", context);
        
        assertTrue(result.isSuccess());
        assertEquals("node-1", result.getNodeId());
    }
    
    @Test
    @DisplayName("应拒绝执行已禁用的执行器")
    void testExecuteDisabledNode() {
        NodeExecutor executor = createTestExecutor("test", "Test Executor");
        registry.register(executor);
        service.disableExecutor("test");
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test", new HashMap<>()
        );
        
        NodeExecutionResult result = service.executeNode("test", context);
        
        assertTrue(result.isFailed());
        assertTrue(result.getErrorMessage().contains("disabled"));
    }
    
    @Test
    @DisplayName("应拒绝执行不存在的执行器")
    void testExecuteNonExistentNode() {
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test", new HashMap<>()
        );
        
        NodeExecutionResult result = service.executeNode("non-existent", context);
        
        assertTrue(result.isFailed());
        // 错误消息包含 "Executor is disabled" 因为 isExecutorEnabled 返回 false
        assertNotNull(result.getErrorMessage());
    }
    
    @Test
    @DisplayName("应获取禁用的执行器列表")
    void testGetDisabledExecutors() {
        NodeExecutor executor1 = createTestExecutor("test1", "Test 1");
        NodeExecutor executor2 = createTestExecutor("test2", "Test 2");
        registry.register(executor1);
        registry.register(executor2);
        
        service.disableExecutor("test1");
        
        Map<String, Boolean> disabled = service.getDisabledExecutors();
        
        assertTrue(disabled.containsKey("test1"));
        assertFalse(disabled.containsKey("test2"));
    }
    
    @Test
    @DisplayName("应获取注册中心")
    void testGetRegistry() {
        assertSame(registry, service.getRegistry());
    }
    
    @Test
    @DisplayName("应处理 null 类型")
    void testNullType() {
        assertFalse(service.isExecutorEnabled(null));
        assertFalse(service.disableExecutor(null));
        assertFalse(service.enableExecutor(null));
        assertNull(service.getExecutor(null));
    }
    
    @Test
    @DisplayName("应处理执行异常")
    void testExecuteWithException() {
        NodeExecutor failingExecutor = new NodeExecutor() {
            @Override
            public String getType() {
                return "failing";
            }
            
            @Override
            public NodeExecutionResult execute(NodeExecutionContext context) throws Exception {
                throw new RuntimeException("Execution failed");
            }
        };
        registry.register(failingExecutor);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "failing", new HashMap<>()
        );
        
        NodeExecutionResult result = service.executeNode("failing", context);
        
        assertTrue(result.isFailed());
        assertTrue(result.getErrorMessage().contains("Execution failed"));
    }
    
    /**
     * 创建测试执行器
     */
    private NodeExecutor createTestExecutor(String type, String name) {
        return new NodeExecutor() {
            @Override
            public String getType() {
                return type;
            }
            
            @Override
            public String getName() {
                return name;
            }
            
            @Override
            public NodeExecutionResult execute(NodeExecutionContext context) {
                return NodeExecutionResult.success(
                    context.getNodeId(),
                    new HashMap<>(),
                    java.time.LocalDateTime.now(),
                    java.time.LocalDateTime.now()
                );
            }
        };
    }
}
