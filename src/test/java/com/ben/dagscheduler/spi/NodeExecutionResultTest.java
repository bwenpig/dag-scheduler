package com.ben.dagscheduler.spi;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.HashMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

/**
 * 节点执行结果测试
 * 
 * @author Ben
 */
@DisplayName("NodeExecutionResult Tests")
class NodeExecutionResultTest {
    
    @Test
    @DisplayName("应创建成功结果")
    void testSuccess() {
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusSeconds(2);
        Map<String, Object> outputs = new HashMap<>();
        outputs.put("result", "success");
        
        NodeExecutionResult result = NodeExecutionResult.success(
            "node-1", outputs, start, end
        );
        
        assertEquals("node-1", result.getNodeId());
        assertEquals(ExecutionStatus.SUCCESS, result.getStatus());
        assertEquals("success", result.getOutput("result"));
        assertNull(result.getErrorMessage());
        assertTrue(result.isSuccess());
        assertFalse(result.isFailed());
        assertEquals(2000, result.getDurationMs());
    }
    
    @Test
    @DisplayName("应创建失败结果（带消息）")
    void testFailedWithMessage() {
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusSeconds(1);
        
        NodeExecutionResult result = NodeExecutionResult.failed(
            "node-1", "Something went wrong", "stack trace", start, end
        );
        
        assertEquals("node-1", result.getNodeId());
        assertEquals(ExecutionStatus.FAILED, result.getStatus());
        assertEquals("Something went wrong", result.getErrorMessage());
        assertEquals("stack trace", result.getErrorStack());
        assertFalse(result.isSuccess());
        assertTrue(result.isFailed());
        assertEquals(1000, result.getDurationMs());
    }
    
    @Test
    @DisplayName("应创建失败结果（从异常）")
    void testFailedFromException() {
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusSeconds(1);
        Exception ex = new RuntimeException("Test exception");
        
        NodeExecutionResult result = NodeExecutionResult.failed(
            "node-1", ex, start, end
        );
        
        assertEquals(ExecutionStatus.FAILED, result.getStatus());
        assertEquals("Test exception", result.getErrorMessage());
        assertTrue(result.getErrorStack().contains("RuntimeException"));
        assertTrue(result.isFailed());
    }
    
    @Test
    @DisplayName("应创建取消结果")
    void testCancelled() {
        NodeExecutionResult result = NodeExecutionResult.cancelled("node-1");
        
        assertEquals("node-1", result.getNodeId());
        assertEquals(ExecutionStatus.CANCELLED, result.getStatus());
        assertNull(result.getErrorMessage());
        assertFalse(result.isSuccess());
        assertFalse(result.isFailed());
    }
    
    @Test
    @DisplayName("应创建超时结果")
    void testTimeout() {
        NodeExecutionResult result = NodeExecutionResult.timeout("node-1", 30000);
        
        assertEquals("node-1", result.getNodeId());
        assertEquals(ExecutionStatus.TIMEOUT, result.getStatus());
        assertTrue(result.getErrorMessage().contains("timeout"));
        assertEquals(30000, result.getDurationMs());
    }
    
    @Test
    @DisplayName("应返回输出数据的副本")
    void testOutputsAreCopied() {
        Map<String, Object> outputs = new HashMap<>();
        outputs.put("key", "value");
        
        LocalDateTime now = LocalDateTime.now();
        NodeExecutionResult result = NodeExecutionResult.success(
            "node-1", outputs, now, now
        );
        
        outputs.put("newKey", "newValue");
        
        assertFalse(result.getOutputs().containsKey("newKey"));
        assertEquals(1, result.getOutputs().size());
    }
    
    @Test
    @DisplayName("应处理 null 输出")
    void testNullOutputs() {
        LocalDateTime now = LocalDateTime.now();
        NodeExecutionResult result = NodeExecutionResult.success(
            "node-1", null, now, now
        );
        
        assertNotNull(result.getOutputs());
        assertTrue(result.getOutputs().isEmpty());
    }
    
    @Test
    @DisplayName("应计算正确的执行耗时")
    void testDurationCalculation() {
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusSeconds(1);
        
        NodeExecutionResult result = NodeExecutionResult.success(
            "node-1", new HashMap<>(), start, end
        );
        
        assertTrue(result.getDurationMs() >= 0);
    }
    
    @Test
    @DisplayName("应处理 null 时间")
    void testNullTimes() {
        NodeExecutionResult result = NodeExecutionResult.success(
            "node-1", new HashMap<>(), null, null
        );
        
        assertEquals(0, result.getDurationMs());
        assertNull(result.getStartTime());
        assertNull(result.getEndTime());
    }
}
