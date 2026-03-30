package com.ben.dagscheduler.spi;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.HashMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

/**
 * 节点执行上下文测试
 * 
 * @author Ben
 */
@DisplayName("NodeExecutionContext Tests")
class NodeExecutionContextTest {
    
    @Test
    @DisplayName("应正确初始化上下文")
    void testInitialization() {
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("param1", "value1");
        inputs.put("param2", 123);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test-type", inputs, 5000
        );
        
        assertEquals("node-1", context.getNodeId());
        assertEquals("Test Node", context.getNodeName());
        assertEquals("test-type", context.getNodeType());
        assertEquals(5000, context.getTimeoutMs());
        assertTrue(context.hasTimeout());
    }
    
    @Test
    @DisplayName("应使用默认超时时间")
    void testDefaultTimeout() {
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test-type", new HashMap<>()
        );
        
        assertEquals(0, context.getTimeoutMs());
        assertFalse(context.hasTimeout());
    }
    
    @Test
    @DisplayName("应处理 null 输入")
    void testNullInputs() {
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test-type", null
        );
        
        assertNotNull(context.getInputs());
        assertTrue(context.getInputs().isEmpty());
    }
    
    @Test
    @DisplayName("应获取输入参数")
    void testGetInput() {
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("stringParam", "hello");
        inputs.put("intParam", 42);
        inputs.put("boolParam", true);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test-type", inputs
        );
        
        assertEquals("hello", context.getInput("stringParam"));
        assertEquals(42, context.getInput("intParam"));
        assertEquals(true, context.getInput("boolParam"));
        assertNull(context.getInput("nonExistent"));
    }
    
    @Test
    @DisplayName("应获取带类型的输入参数")
    void testGetInputWithType() {
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("stringParam", "hello");
        inputs.put("intParam", 42);
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test-type", inputs
        );
        
        String str = context.getInput("stringParam", String.class);
        Integer num = context.getInput("intParam", Integer.class);
        String missing = context.getInput("missing", String.class);
        
        assertEquals("hello", str);
        assertEquals(42, num);
        assertNull(missing);
    }
    
    @Test
    @DisplayName("应返回输入的副本")
    void testInputsAreCopied() {
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("param", "value");
        
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test-type", inputs
        );
        
        // 修改原始输入不应影响上下文
        inputs.put("newParam", "newValue");
        
        assertFalse(context.getInputs().containsKey("newParam"));
        assertEquals(1, context.getInputs().size());
    }
    
    @Test
    @DisplayName("应设置和获取共享数据")
    void testSharedData() {
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test-type", new HashMap<>()
        );
        
        context.setSharedData("key1", "value1");
        context.setSharedData("key2", 123);
        
        assertEquals("value1", context.getSharedData("key1"));
        assertEquals(123, context.getSharedData("key2"));
        assertNull(context.getSharedData("nonExistent"));
    }
    
    @Test
    @DisplayName("共享数据应线程安全")
    void testSharedDataThreadSafe() throws InterruptedException {
        NodeExecutionContext context = new NodeExecutionContext(
            "node-1", "Test Node", "test-type", new HashMap<>()
        );
        
        int threadCount = 10;
        Thread[] threads = new Thread[threadCount];
        
        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            threads[i] = new Thread(() -> {
                context.setSharedData("key-" + index, "value-" + index);
            });
            threads[i].start();
        }
        
        for (Thread thread : threads) {
            thread.join();
        }
        
        assertEquals(threadCount, context.getSharedData().size());
    }
}
