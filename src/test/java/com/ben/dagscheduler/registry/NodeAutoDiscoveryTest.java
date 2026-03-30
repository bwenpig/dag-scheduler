package com.ben.dagscheduler.registry;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.annotation.NodeComponent;

/**
 * 节点自动发现测试
 * 
 * @author Ben
 */
@DisplayName("ExecutorAutoDiscovery Tests")
class NodeAutoDiscoveryTest {
    
    private ExecutorRegistry registry;
    private ExecutorAutoDiscovery autoDiscovery;
    
    @BeforeEach
    void setUp() {
        registry = new ExecutorRegistry();
        autoDiscovery = new ExecutorAutoDiscovery(registry);
    }
    
    @Test
    @DisplayName("应处理空执行器列表")
    void testEmptyExecutors() {
        autoDiscovery.registerExecutors(new ArrayList<>());
        
        assertEquals(0, registry.size());
    }
    
    @Test
    @DisplayName("应注册带有@NodeComponent 注解的执行器")
    void testRegisterAnnotatedExecutors() {
        NodeExecutor executor = new TestNodeComponent();
        List<NodeExecutor> executors = List.of(executor);
        
        autoDiscovery.registerExecutors(executors);
        
        assertEquals(1, registry.size());
        assertTrue(registry.hasExecutor("test"));
    }
    
    @Test
    @DisplayName("应跳过禁用的执行器")
    void testSkipDisabledExecutor() {
        NodeExecutor executor = new TestDisabledComponent();
        List<NodeExecutor> executors = List.of(executor);
        
        autoDiscovery.registerExecutors(executors);
        
        assertEquals(0, registry.size());
        assertFalse(registry.hasExecutor("disabled"));
    }
    
    @Test
    @DisplayName("应处理执行器初始化异常")
    void testHandleInitException() {
        NodeExecutor executor = new NodeExecutor() {
            @Override
            public String getType() {
                return "failing";
            }
            
            @Override
            public void init() throws Exception {
                throw new RuntimeException("Init failed");
            }
            
            @Override
            public NodeExecutionResult execute(NodeExecutionContext context) {
                return null;
            }
        };
        
        // 不应抛出异常，应该捕获并记录
        assertDoesNotThrow(() -> autoDiscovery.registerExecutors(List.of(executor)));
    }
    
    @Test
    @DisplayName("应注册多个执行器")
    void testRegisterMultipleExecutors() {
        List<NodeExecutor> executors = List.of(
            new TestNodeComponent(),
            new AnotherTestComponent()
        );
        
        autoDiscovery.registerExecutors(executors);
        
        assertEquals(2, registry.size());
        assertTrue(registry.hasExecutor("test"));
        assertTrue(registry.hasExecutor("another"));
    }
    
    @Test
    @DisplayName("应正确设置执行器信息")
    void testExecutorInfo() {
        List<NodeExecutor> executors = List.of(new TestNodeComponent());
        
        autoDiscovery.registerExecutors(executors);
        
        Map<String, ExecutorRegistry.ExecutorInfo> infos = registry.getExecutorInfos();
        ExecutorRegistry.ExecutorInfo info = infos.get("test");
        
        assertNotNull(info);
        assertEquals("test", info.getType());
        assertEquals("Test Executor", info.getName());
        assertEquals("A test executor", info.getDescription());
        assertTrue(info.isEnabled());
    }
    
    /**
     * 测试用节点组件
     */
    @NodeComponent(value = "test", name = "Test Executor", description = "A test executor")
    static class TestNodeComponent implements NodeExecutor {
        
        @Override
        public String getType() {
            return "test";
        }
        
        @Override
        public String getName() {
            return "Test Executor";
        }
        
        @Override
        public String getDescription() {
            return "A test executor";
        }
        
        @Override
        public NodeExecutionResult execute(NodeExecutionContext context) {
            return NodeExecutionResult.success(
                context.getNodeId(),
                new java.util.HashMap<>(),
                java.time.LocalDateTime.now(),
                java.time.LocalDateTime.now()
            );
        }
    }
    
    /**
     * 测试用禁用组件
     */
    @NodeComponent(value = "disabled", enabled = false)
    static class TestDisabledComponent implements NodeExecutor {
        
        @Override
        public String getType() {
            return "disabled";
        }
        
        @Override
        public NodeExecutionResult execute(NodeExecutionContext context) {
            return null;
        }
    }
    
    /**
     * 另一个测试组件
     */
    @NodeComponent(value = "another", name = "Another Executor")
    static class AnotherTestComponent implements NodeExecutor {
        
        @Override
        public String getType() {
            return "another";
        }
        
        @Override
        public String getName() {
            return "Another Executor";
        }
        
        @Override
        public NodeExecutionResult execute(NodeExecutionContext context) {
            return NodeExecutionResult.success(
                context.getNodeId(),
                new java.util.HashMap<>(),
                java.time.LocalDateTime.now(),
                java.time.LocalDateTime.now()
            );
        }
    }
}
