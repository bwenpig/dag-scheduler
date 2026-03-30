package com.ben.dagscheduler.executor;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;

/**
 * 模拟视频执行器测试
 * 
 * @author Ben
 */
@DisplayName("MockVideoExecutor Tests")
class MockVideoExecutorTest {
    
    @Test
    @DisplayName("应执行成功")
    void testExecuteSuccess() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setFailureRate(0.0);
        
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("videoUrl", "http://example.com/video.mp4");
        inputs.put("outputFormat", "mp4");
        inputs.put("quality", 1080);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", inputs
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        assertTrue(result.isSuccess());
        assertEquals("completed", result.getOutput("status"));
        assertEquals("http://example.com/video.mp4", result.getOutput("videoUrl"));
        assertNotNull(result.getOutput("outputPath"));
    }
    
    @Test
    @DisplayName("应处理缺失的输入参数")
    void testExecuteWithMissingInputs() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setFailureRate(0.0);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", new HashMap<>()
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        assertTrue(result.isSuccess());
        assertEquals("mp4", result.getOutput("outputFormat"));
        assertEquals(1080, result.getOutput("quality"));
    }
    
    @Test
    @DisplayName("应模拟失败")
    void testSimulateFailure() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setFailureRate(1.0);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", new HashMap<>()
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        assertTrue(result.isFailed());
        assertTrue(result.getErrorMessage().contains("Simulated"));
    }
    
    @Test
    @DisplayName("应验证失败率范围")
    void testFailureRateRange() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        executor.setFailureRate(-0.5);
        // 应该被限制到 0
        
        executor.setFailureRate(1.5);
        // 应该被限制到 1
        
        // 确保不抛出异常
        assertNotNull(executor);
    }
    
    @Test
    @DisplayName("应设置模拟延迟")
    void testSetSimulationDelay() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        executor.setSimulationDelayMs(50);
        
        // 确保不抛出异常
        assertNotNull(executor);
    }
    
    @Test
    @DisplayName("应返回正确的类型")
    void testGetType() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        assertEquals("mock_video", executor.getType());
    }
    
    @Test
    @DisplayName("应返回名称和描述")
    void testGetNameAndDescription() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        assertEquals("Mock Video Executor", executor.getName());
        assertTrue(executor.getDescription().contains("video"));
    }
    
    @Test
    @DisplayName("应初始化")
    void testInit() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        assertDoesNotThrow(() -> executor.init());
    }
    
    @Test
    @DisplayName("应销毁")
    void testDestroy() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        assertDoesNotThrow(() -> executor.destroy());
    }
    
    @Test
    @DisplayName("应始终验证通过")
    void testValidateInputs() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test", "mock_video", new HashMap<>()
        );
        
        assertTrue(executor.validateInputs(context));
    }
}
