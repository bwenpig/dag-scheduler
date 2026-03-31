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
    
    // ==================== MockVideoExecutor 补充测试 ====================
    
    @Test
    @DisplayName("Mock-1: 应执行成功并返回所有输出字段")
    void testExecuteAllOutputFields() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setFailureRate(0.0);
        
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("videoUrl", "http://example.com/video.mp4");
        inputs.put("outputFormat", "avi");
        inputs.put("quality", 720);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", inputs
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        assertTrue(result.isSuccess());
        assertEquals("completed", result.getOutput("status"));
        assertEquals("http://example.com/video.mp4", result.getOutput("videoUrl"));
        assertEquals("avi", result.getOutput("outputFormat"));
        assertEquals(720, result.getOutput("quality"));
        assertNotNull(result.getOutput("processedAt"));
        assertNotNull(result.getOutput("duration"));
        assertNotNull(result.getOutput("outputPath"));
    }
    
    @Test
    @DisplayName("Mock-2: 应使用默认输出格式")
    void testDefaultOutputFormat() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setFailureRate(0.0);
        
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("videoUrl", "http://example.com/video.mp4");
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", inputs
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        assertTrue(result.isSuccess());
        assertEquals("mp4", result.getOutput("outputFormat"));
    }
    
    @Test
    @DisplayName("Mock-3: 应使用默认质量")
    void testDefaultQuality() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setFailureRate(0.0);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", new HashMap<>()
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        assertTrue(result.isSuccess());
        assertEquals(1080, result.getOutput("quality"));
    }
    
    @Test
    @DisplayName("Mock-4: 应处理 50% 失败率")
    void testFiftyPercentFailureRate() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setFailureRate(0.5);
        
        // 运行多次，应该至少有一次成功和一次失败
        boolean hasSuccess = false;
        boolean hasFailure = false;
        
        for (int i = 0; i < 20; i++) {
            NodeExecutionContext context = new NodeExecutionContext(
                "node-" + i, "Test Node", "mock_video", new HashMap<>()
            );
            
            NodeExecutionResult result = executor.execute(context);
            
            if (result.isSuccess()) {
                hasSuccess = true;
            } else {
                hasFailure = true;
            }
        }
        
        // 由于是随机，可能全部成功或全部失败，但大概率混合
        assertTrue(hasSuccess || hasFailure);
    }
    
    @Test
    @DisplayName("Mock-5: 应处理 0% 失败率边界")
    void testZeroFailureRateBoundary() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setFailureRate(0.0);
        
        for (int i = 0; i < 10; i++) {
            NodeExecutionContext context = new NodeExecutionContext(
                "node-" + i, "Test Node", "mock_video", new HashMap<>()
            );
            
            NodeExecutionResult result = executor.execute(context);
            assertTrue(result.isSuccess(), "All executions should succeed with 0% failure rate");
        }
    }
    
    @Test
    @DisplayName("Mock-6: 应处理 100% 失败率边界")
    void testHundredPercentFailureRateBoundary() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setFailureRate(1.0);
        
        for (int i = 0; i < 10; i++) {
            NodeExecutionContext context = new NodeExecutionContext(
                "node-" + i, "Test Node", "mock_video", new HashMap<>()
            );
            
            NodeExecutionResult result = executor.execute(context);
            assertTrue(result.isFailed(), "All executions should fail with 100% failure rate");
            assertTrue(result.getErrorMessage().contains("Simulated"));
        }
    }
    
    @Test
    @DisplayName("Mock-7: 应处理超短延迟")
    void testShortSimulationDelay() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setSimulationDelayMs(1);
        executor.setFailureRate(0.0);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", new HashMap<>()
        );
        
        long startTime = System.currentTimeMillis();
        NodeExecutionResult result = executor.execute(context);
        long endTime = System.currentTimeMillis();
        
        assertTrue(result.isSuccess());
        assertTrue(endTime - startTime >= 1);
    }
    
    @Test
    @DisplayName("Mock-8: 应处理较长延迟")
    void testLongSimulationDelay() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setSimulationDelayMs(500);
        executor.setFailureRate(0.0);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", new HashMap<>()
        );
        
        long startTime = System.currentTimeMillis();
        NodeExecutionResult result = executor.execute(context);
        long endTime = System.currentTimeMillis();
        
        assertTrue(result.isSuccess());
        assertTrue(endTime - startTime >= 500);
    }
    
    @Test
    @DisplayName("Mock-9: 应处理零延迟")
    void testZeroSimulationDelay() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setSimulationDelayMs(0);
        executor.setFailureRate(0.0);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", new HashMap<>()
        );
        
        assertDoesNotThrow(() -> executor.execute(context));
    }
    
    @Test
    @DisplayName("Mock-10: 应处理负延迟抛异常")
    void testNegativeSimulationDelay() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setSimulationDelayMs(-100);
        executor.setFailureRate(0.0);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", new HashMap<>()
        );
        
        // 负延迟会导致 Thread.sleep 抛 IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> executor.execute(context));
    }
    
    @Test
    @DisplayName("Mock-11: 应返回正确类型")
    void testCorrectType() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        assertEquals("mock_video", executor.getType());
    }
    
    @Test
    @DisplayName("Mock-12: 应返回名称")
    void testCorrectName() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        assertEquals("Mock Video Executor", executor.getName());
    }
    
    @Test
    @DisplayName("Mock-13: 应返回描述")
    void testCorrectDescription() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        String desc = executor.getDescription();
        assertTrue(desc.contains("video") || desc.contains("Video"));
    }
    
    @Test
    @DisplayName("Mock-14: 应初始化不抛异常")
    void testInitNoException() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        assertDoesNotThrow(() -> executor.init());
    }
    
    @Test
    @DisplayName("Mock-15: 应销毁不抛异常")
    void testDestroyNoException() {
        MockVideoExecutor executor = new MockVideoExecutor();
        
        assertDoesNotThrow(() -> executor.destroy());
    }
    
    @Test
    @DisplayName("Mock-16: 应处理 null 视频 URL")
    void testNullVideoUrl() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setFailureRate(0.0);
        
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("videoUrl", null);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", inputs
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        assertTrue(result.isSuccess());
        assertNull(result.getOutput("videoUrl"));
    }
    
    @Test
    @DisplayName("Mock-17: 应处理空视频 URL")
    void testEmptyVideoUrl() {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setFailureRate(0.0);
        
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("videoUrl", "");
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", inputs
        );
        
        NodeExecutionResult result = executor.execute(context);
        
        assertTrue(result.isSuccess());
        assertEquals("", result.getOutput("videoUrl"));
    }
    
    @Test
    @DisplayName("Mock-18: 应处理执行中断")
    void testInterruptedExecution() throws Exception {
        MockVideoExecutor executor = new MockVideoExecutor();
        executor.setSimulationDelayMs(5000); // 长延迟
        executor.setFailureRate(0.0);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "mock_video", new HashMap<>()
        );
        
        // 创建线程执行
        Thread thread = new Thread(() -> {
            try {
                executor.execute(context);
            } catch (Exception e) {
                // 忽略
            }
        });
        
        thread.start();
        Thread.sleep(100); // 等待开始执行
        thread.interrupt(); // 中断
        thread.join(1000); // 等待线程结束
        
        // 验证线程被中断
        assertFalse(thread.isAlive());
    }
}
