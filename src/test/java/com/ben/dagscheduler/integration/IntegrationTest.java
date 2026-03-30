package com.ben.dagscheduler.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import com.ben.dagscheduler.registry.ExecutorRegistry;
import com.ben.dagscheduler.registry.ExecutorAutoDiscovery;
import com.ben.dagscheduler.service.ExecutorRegistrationService;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.executor.MockVideoExecutor;
import com.ben.dagscheduler.executor.PythonScriptExecutor;

/**
 * 集成测试
 * 
 * 测试 SPI 框架的完整集成
 * 
 * @author Ben
 */
@DisplayName("Integration Tests")
class IntegrationTest {
    
    private ExecutorRegistry registry;
    private ExecutorRegistrationService service;
    
    @BeforeEach
    void setUp() {
        registry = new ExecutorRegistry();
        service = new ExecutorRegistrationService(registry);
    }
    
    @Test
    @DisplayName("应注册并执行 MockVideoExecutor")
    void testMockVideoExecutorIntegration() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        boolean registered = service.registerExecutor(executor);
        assertTrue(registered);
        
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("videoUrl", "http://test.com/video.mp4");
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Video Node", "mock_video", inputs
        );
        
        NodeExecutionResult result = service.executeNode("mock_video", context);
        
        assertTrue(result.isSuccess());
        assertEquals("node-1", result.getNodeId());
        assertNotNull(result.getOutput("outputPath"));
    }
    
    @Test
    @DisplayName("应注册并执行 PythonScriptExecutor")
    void testPythonScriptExecutorIntegration() {
        PythonScriptExecutor executor = new PythonScriptExecutor();
        
        boolean registered = service.registerExecutor(executor);
        assertTrue(registered);
        
        assertTrue(registry.hasExecutor("python_script"));
        assertEquals("Python Script Executor", registry.getExecutor("python_script").getName());
    }
    
    @Test
    @DisplayName("应自动发现执行器")
    void testAutoDiscovery() {
        ExecutorAutoDiscovery autoDiscovery = new ExecutorAutoDiscovery(registry);
        
        MockVideoExecutor executor1 = new MockVideoExecutor();
        PythonScriptExecutor executor2 = new PythonScriptExecutor();
        
        autoDiscovery.registerExecutors(java.util.List.of(executor1, executor2));
        
        assertEquals(2, registry.size());
        assertTrue(registry.hasExecutor("mock_video"));
        assertTrue(registry.hasExecutor("python_script"));
    }
    
    @Test
    @DisplayName("应禁用和启用执行器")
    void testDisableAndEnable() {
        MockVideoExecutor executor = new MockVideoExecutor();
        service.registerExecutor(executor);
        
        // 禁用
        boolean disabled = service.disableExecutor("mock_video");
        assertTrue(disabled);
        assertFalse(service.isExecutorEnabled("mock_video"));
        
        // 执行应该失败
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test", "mock_video", new HashMap<>()
        );
        NodeExecutionResult result = service.executeNode("mock_video", context);
        assertTrue(result.isFailed());
        
        // 启用
        boolean enabled = service.enableExecutor("mock_video");
        assertTrue(enabled);
        assertTrue(service.isExecutorEnabled("mock_video"));
        
        // 执行应该成功
        result = service.executeNode("mock_video", context);
        assertTrue(result.isSuccess());
    }
    
    @Test
    @DisplayName("应注销执行器")
    void testUnregister() {
        MockVideoExecutor executor = new MockVideoExecutor();
        service.registerExecutor(executor);
        
        assertTrue(registry.hasExecutor("mock_video"));
        
        boolean unregistered = service.unregisterExecutor("mock_video");
        assertTrue(unregistered);
        
        assertFalse(registry.hasExecutor("mock_video"));
    }
    
    @Test
    @DisplayName("应获取所有执行器信息")
    void testGetAllExecutorInfos() {
        service.registerExecutor(new MockVideoExecutor());
        service.registerExecutor(new PythonScriptExecutor());
        
        Set<String> types = registry.getRegisteredTypes();
        
        assertEquals(2, types.size());
        assertTrue(types.contains("mock_video"));
        assertTrue(types.contains("python_script"));
        
        var infos = registry.getExecutorInfos();
        assertEquals(2, infos.size());
        assertTrue(infos.containsKey("mock_video"));
        assertTrue(infos.containsKey("python_script"));
    }
    
    @Test
    @DisplayName("应处理执行链")
    void testExecutionChain() {
        // 注册多个执行器
        service.registerExecutor(new MockVideoExecutor());
        
        // 执行第一个节点
        Map<String, Object> inputs1 = new HashMap<>();
        inputs1.put("videoUrl", "http://test.com/input.mp4");
        NodeExecutionContext context1 = new NodeExecutionContext(
            "node-1", "Video Process", "mock_video", inputs1
        );
        NodeExecutionResult result1 = service.executeNode("mock_video", context1);
        assertTrue(result1.isSuccess());
        
        // 使用第一个节点的输出作为第二个节点的输入
        Map<String, Object> inputs2 = new HashMap<>();
        inputs2.put("previousResult", result1.getOutputs());
        NodeExecutionContext context2 = new NodeExecutionContext(
            "node-2", "Video PostProcess", "mock_video", inputs2
        );
        NodeExecutionResult result2 = service.executeNode("mock_video", context2);
        assertTrue(result2.isSuccess());
    }
    
    @Test
    @DisplayName("应处理并发执行")
    void testConcurrentExecution() throws InterruptedException {
        service.registerExecutor(new MockVideoExecutor());
        
        int threadCount = 5;
        Thread[] threads = new Thread[threadCount];
        NodeExecutionResult[] results = new NodeExecutionResult[threadCount];
        
        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            threads[i] = new Thread(() -> {
                Map<String, Object> inputs = new HashMap<>();
                inputs.put("videoUrl", "http://test.com/video" + index + ".mp4");
                NodeExecutionContext context = new NodeExecutionContext(
                    "node-" + index, "Video " + index, "mock_video", inputs
                );
                results[index] = service.executeNode("mock_video", context);
            });
            threads[i].start();
        }
        
        for (Thread thread : threads) {
            thread.join();
        }
        
        for (NodeExecutionResult result : results) {
            assertTrue(result.isSuccess());
        }
    }
}
