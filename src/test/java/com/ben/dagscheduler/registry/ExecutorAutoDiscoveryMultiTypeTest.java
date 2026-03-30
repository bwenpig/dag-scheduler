package com.ben.dagscheduler.registry;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.annotation.NodeComponent;

/**
 * ExecutorAutoDiscovery 多类型支持测试
 * 
 * @author Ben
 */
@DisplayName("ExecutorAutoDiscovery Multi-Type Tests")
class ExecutorAutoDiscoveryMultiTypeTest {
    
    private ExecutorRegistry registry;
    private ExecutorAutoDiscovery autoDiscovery;
    
    @BeforeEach
    void setUp() {
        registry = new ExecutorRegistry();
        autoDiscovery = new ExecutorAutoDiscovery(registry);
    }
    
    @Test
    @DisplayName("应注册单类型执行器")
    void testRegisterSingleType() {
        SingleTypeExecutor executor = new SingleTypeExecutor();
        
        autoDiscovery.registerExecutors(Arrays.asList(executor));
        
        assertEquals(1, registry.size());
        assertTrue(registry.hasExecutor("single_type"));
        assertSame(executor, registry.getExecutor("single_type"));
    }
    
    @Test
    @DisplayName("应注册多类型执行器到所有类型键")
    void testRegisterMultiType() {
        MultiTypeExecutor executor = new MultiTypeExecutor();
        
        autoDiscovery.registerExecutors(Arrays.asList(executor));
        
        // 应该注册到 3 个类型键下
        assertEquals(3, registry.size());
        assertTrue(registry.hasExecutor("type1"));
        assertTrue(registry.hasExecutor("type2"));
        assertTrue(registry.hasExecutor("type3"));
        
        // 所有类型键应该指向同一个执行器实例
        assertSame(executor, registry.getExecutor("type1"));
        assertSame(executor, registry.getExecutor("type2"));
        assertSame(executor, registry.getExecutor("type3"));
    }
    
    @Test
    @DisplayName("应跳过禁用的执行器")
    void testSkipDisabledExecutor() {
        DisabledExecutor executor = new DisabledExecutor();
        
        autoDiscovery.registerExecutors(Arrays.asList(executor));
        
        assertEquals(0, registry.size());
        assertFalse(registry.hasExecutor("disabled_type"));
    }
    
    @Test
    @DisplayName("应混合注册单类型和多类型执行器")
    void testMixedRegistration() {
        SingleTypeExecutor singleExecutor = new SingleTypeExecutor();
        MultiTypeExecutor multiExecutor = new MultiTypeExecutor();
        
        autoDiscovery.registerExecutors(Arrays.asList(singleExecutor, multiExecutor));
        
        assertEquals(4, registry.size());
        assertTrue(registry.hasExecutor("single_type"));
        assertTrue(registry.hasExecutor("type1"));
        assertTrue(registry.hasExecutor("type2"));
        assertTrue(registry.hasExecutor("type3"));
    }
    
    @Test
    @DisplayName("应处理没有注解的执行器")
    void testExecutorWithoutAnnotation() {
        NoAnnotationExecutor executor = new NoAnnotationExecutor();
        
        autoDiscovery.registerExecutors(Arrays.asList(executor));
        
        assertEquals(1, registry.size());
        assertTrue(registry.hasExecutor("no_annotation"));
    }
    
    @Test
    @DisplayName("应处理空执行器列表")
    void testEmptyExecutorList() {
        autoDiscovery.registerExecutors(Arrays.asList());
        
        assertEquals(0, registry.size());
    }
    
    @Test
    @DisplayName("应处理 null 执行器列表")
    void testNullExecutorList() {
        autoDiscovery.registerExecutors(null);
        
        assertEquals(0, registry.size());
    }
    
    /**
     * 单类型执行器
     */
    @NodeComponent(value = "single_type", name = "Single Type Executor")
    static class SingleTypeExecutor implements NodeExecutor {
        @Override
        public String getType() {
            return "single_type";
        }
        
        @Override
        public String getName() {
            return "Single Type Executor";
        }
        
        @Override
        public String getDescription() {
            return "Single type test executor";
        }
        
        @Override
        public NodeExecutionResult execute(NodeExecutionContext context) {
            return NodeExecutionResult.success(
                context.getNodeId(),
                new HashMap<>(),
                LocalDateTime.now(),
                LocalDateTime.now()
            );
        }
    }
    
    /**
     * 多类型执行器
     */
    @NodeComponent(
        value = "primary_type",
        types = {"type1", "type2", "type3"},
        name = "Multi Type Executor"
    )
    static class MultiTypeExecutor implements NodeExecutor {
        @Override
        public String getType() {
            return "primary_type";
        }
        
        @Override
        public String getName() {
            return "Multi Type Executor";
        }
        
        @Override
        public String getDescription() {
            return "Multi type test executor";
        }
        
        @Override
        public NodeExecutionResult execute(NodeExecutionContext context) {
            return NodeExecutionResult.success(
                context.getNodeId(),
                new HashMap<>(),
                LocalDateTime.now(),
                LocalDateTime.now()
            );
        }
    }
    
    /**
     * 禁用执行器
     */
    @NodeComponent(value = "disabled_type", enabled = false)
    static class DisabledExecutor implements NodeExecutor {
        @Override
        public String getType() {
            return "disabled_type";
        }
        
        @Override
        public String getName() {
            return "Disabled Executor";
        }
        
        @Override
        public String getDescription() {
            return "Disabled test executor";
        }
        
        @Override
        public NodeExecutionResult execute(NodeExecutionContext context) {
            return NodeExecutionResult.success(
                context.getNodeId(),
                new HashMap<>(),
                LocalDateTime.now(),
                LocalDateTime.now()
            );
        }
    }
    
    /**
     * 没有注解的执行器
     */
    static class NoAnnotationExecutor implements NodeExecutor {
        @Override
        public String getType() {
            return "no_annotation";
        }
        
        @Override
        public String getName() {
            return "No Annotation Executor";
        }
        
        @Override
        public String getDescription() {
            return "Executor without annotation";
        }
        
        @Override
        public NodeExecutionResult execute(NodeExecutionContext context) {
            return NodeExecutionResult.success(
                context.getNodeId(),
                new HashMap<>(),
                LocalDateTime.now(),
                LocalDateTime.now()
            );
        }
    }
}
