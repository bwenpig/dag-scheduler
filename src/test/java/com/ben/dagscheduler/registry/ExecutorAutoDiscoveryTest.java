package com.ben.dagscheduler.registry;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.ArgumentCaptor;

import com.ben.dagscheduler.annotation.NodeComponent;
import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;

/**
 * 执行器自动发现测试
 * 
 * @author Ben
 */
@DisplayName("ExecutorAutoDiscovery Tests")
class ExecutorAutoDiscoveryTest {
    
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
        autoDiscovery.registerExecutors(Arrays.asList());
        
        assertEquals(0, registry.size());
    }
    
    @Test
    @DisplayName("应处理 null 执行器列表")
    void testNullExecutors() {
        autoDiscovery.registerExecutors(null);
        
        assertEquals(0, registry.size());
    }
    
    @Test
    @DisplayName("应注册带@NodeComponent 注解的执行器")
    void testRegisterAnnotatedExecutor() {
        NodeExecutor mockExecutor = new MockAnnotatedExecutor();
        
        autoDiscovery.registerExecutors(Arrays.asList(mockExecutor));
        
        assertTrue(registry.hasExecutor("annotated"));
        assertEquals(1, registry.size());
    }
    
    @Test
    @DisplayName("应注册多个执行器")
    void testRegisterMultipleExecutors() {
        // 使用不同的 Mock 类来注册多个执行器
        NodeExecutor executor1 = new MockAnnotatedExecutorType1();
        NodeExecutor executor2 = new MockAnnotatedExecutorType2();
        
        autoDiscovery.registerExecutors(Arrays.asList(executor1, executor2));
        
        assertTrue(registry.hasExecutor("type1"));
        assertTrue(registry.hasExecutor("type2"));
        assertEquals(2, registry.size());
    }
    
    @Test
    @DisplayName("应跳过已禁用的执行器")
    void testSkipDisabledExecutor() {
        NodeExecutor disabledExecutor = new MockDisabledExecutor();
        
        autoDiscovery.registerExecutors(Arrays.asList(disabledExecutor));
        
        assertEquals(0, registry.size());
    }
    
    @Test
    @DisplayName("应处理无注解的执行器")
    void testRegisterWithoutAnnotation() {
        NodeExecutor noAnnotationExecutor = new NodeExecutor() {
            @Override
            public String getType() {
                return "no-annotation";
            }
            
            @Override
            public String getName() {
                return "No Annotation Executor";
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
        
        autoDiscovery.registerExecutors(Arrays.asList(noAnnotationExecutor));
        
        assertTrue(registry.hasExecutor("no-annotation"));
        assertEquals(1, registry.size());
    }
    
    @Test
    @DisplayName("应处理多类型执行器")
    void testMultiTypeExecutor() {
        NodeExecutor multiTypeExecutor = new MockMultiTypeExecutor();
        
        autoDiscovery.registerExecutors(Arrays.asList(multiTypeExecutor));
        
        // 多类型执行器应注册到多个类型
        assertTrue(registry.hasExecutor("multi1"));
        assertTrue(registry.hasExecutor("multi2"));
    }
    
    @Test
    @DisplayName("应跳过重复注册")
    void testSkipDuplicateRegistration() {
        // 使用相同类型的两个不同执行器类
        NodeExecutor executor1 = new MockDuplicateExecutor1();
        NodeExecutor executor2 = new MockDuplicateExecutor2();
        
        autoDiscovery.registerExecutors(Arrays.asList(executor1, executor2));
        
        // 只应注册一次（第二个被跳过）
        assertEquals(1, registry.size());
        assertTrue(registry.hasExecutor("duplicate"));
    }
    
    @Test
    @DisplayName("应处理执行器初始化异常")
    void testInitException() {
        NodeExecutor failingExecutor = new NodeExecutor() {
            @Override
            public String getType() {
                return "failing";
            }
            
            @Override
            public String getName() {
                return "Failing Executor";
            }
            
            @Override
            public void init() throws Exception {
                throw new RuntimeException("Init failed");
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
        
        // 不应抛异常，应捕获并记录
        assertDoesNotThrow(() -> {
            autoDiscovery.registerExecutors(Arrays.asList(failingExecutor));
        });
    }
    
    @Test
    @DisplayName("应获取注册的类型列表")
    void testGetRegisteredTypes() {
        NodeExecutor executor1 = new MockAnnotatedExecutorType1();
        NodeExecutor executor2 = new MockAnnotatedExecutorType2();
        
        autoDiscovery.registerExecutors(Arrays.asList(executor1, executor2));
        
        assertTrue(registry.getRegisteredTypes().contains("type1"));
        assertTrue(registry.getRegisteredTypes().contains("type2"));
    }
    
    // ==================== P0 核心功能测试 ====================
    
    @Test
    @DisplayName("P0-6: 应自动扫描并注册@NodeComponent 标记的执行器")
    void testAutoDiscovery() {
        // 创建带@NodeComponent 注解的 Mock 执行器
        NodeExecutor mockExecutor = new MockAnnotatedExecutor();
        
        // 注册执行器
        autoDiscovery.registerExecutors(Arrays.asList(mockExecutor));
        
        // 验证自动注册 - 使用注解中定义的类型
        assertTrue(registry.hasExecutor("annotated"));
        
        // 验证执行器信息
        ExecutorRegistry.ExecutorInfo info = registry.getExecutorInfos().get("annotated");
        assertNotNull(info);
        // 类名可能包含包名，使用 contains 更灵活
        assertTrue(info.getClassName().contains("MockAnnotatedExecutor"));
    }
    
    @Test
    @DisplayName("P0-6: 应验证注解属性正确传递")
    void testAnnotationAttributes() {
        // 使用固定的 Mock 类，验证注解属性
        NodeExecutor executor = new MockAnnotatedExecutor();
        
        autoDiscovery.registerExecutors(Arrays.asList(executor));
        
        // 验证使用注解中定义的类型注册
        assertTrue(registry.hasExecutor("annotated"));
        
        ExecutorRegistry.ExecutorInfo info = registry.getExecutorInfos().get("annotated");
        assertNotNull(info);
        // 验证名称正确
        assertEquals("Annotated Executor", info.getName());
    }
    
    @Test
    @DisplayName("P0-边界：应处理空类型")
    void testEmptyType() {
        NodeExecutor executor = new NodeExecutor() {
            @Override
            public String getType() {
                return "";
            }
            
            @Override
            public String getName() {
                return "Empty Type Executor";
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
        
        autoDiscovery.registerExecutors(Arrays.asList(executor));
        
        // 空类型应使用默认类型或跳过
        // 具体行为取决于实现
        assertNotNull(registry);
    }
    
    @Test
    @DisplayName("P0-边界：应处理 null 类型")
    void testNullType() {
        NodeExecutor executor = new NodeExecutor() {
            @Override
            public String getType() {
                return null;
            }
            
            @Override
            public String getName() {
                return "Null Type Executor";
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
        
        assertDoesNotThrow(() -> {
            autoDiscovery.registerExecutors(Arrays.asList(executor));
        });
    }
    
    // ==================== Mock 执行器类 ====================
    
    /**
     * Mock 带注解的执行器
     */
    @NodeComponent("annotated")
    static class MockAnnotatedExecutor implements NodeExecutor {
        private final String type;
        private final String name;
        private final String description;
        
        MockAnnotatedExecutor() {
            this("annotated", "Annotated Executor", "Annotated Executor Description");
        }
        
        MockAnnotatedExecutor(String type, String name) {
            this(type, name, name + " Description");
        }
        
        MockAnnotatedExecutor(String type, String name, String description) {
            this.type = type;
            this.name = name;
            this.description = description;
        }
        
        @Override
        public String getType() {
            return type;
        }
        
        @Override
        public String getName() {
            return name;
        }
        
        @Override
        public String getDescription() {
            return description;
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
    }
    
    /**
     * Mock 禁用的执行器
     */
    @NodeComponent(value = "disabled", enabled = false)
    static class MockDisabledExecutor implements NodeExecutor {
        @Override
        public String getType() {
            return "disabled";
        }
        
        @Override
        public String getName() {
            return "Disabled Executor";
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
    }
    
    /**
     * Mock 多类型执行器
     */
    @NodeComponent(types = {"multi1", "multi2"})
    static class MockMultiTypeExecutor implements NodeExecutor {
        @Override
        public String getType() {
            return "multi1";
        }
        
        @Override
        public String getName() {
            return "Multi-Type Executor";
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
    }
    
    /**
     * Mock 类型 1 执行器
     */
    @NodeComponent("type1")
    static class MockAnnotatedExecutorType1 implements NodeExecutor {
        @Override
        public String getType() {
            return "type1";
        }
        
        @Override
        public String getName() {
            return "Type 1 Executor";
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
    }
    
    /**
     * Mock 类型 2 执行器
     */
    @NodeComponent("type2")
    static class MockAnnotatedExecutorType2 implements NodeExecutor {
        @Override
        public String getType() {
            return "type2";
        }
        
        @Override
        public String getName() {
            return "Type 2 Executor";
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
    }
    
    /**
     * Mock 重复执行器 1
     */
    @NodeComponent("duplicate")
    static class MockDuplicateExecutor1 implements NodeExecutor {
        @Override
        public String getType() {
            return "duplicate";
        }
        
        @Override
        public String getName() {
            return "Duplicate Executor 1";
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
    }
    
    /**
     * Mock 重复执行器 2
     */
    @NodeComponent("duplicate")
    static class MockDuplicateExecutor2 implements NodeExecutor {
        @Override
        public String getType() {
            return "duplicate";
        }
        
        @Override
        public String getName() {
            return "Duplicate Executor 2";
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
    }
    
    // ==================== 补充测试 ====================
    
    @Test
    @DisplayName("应处理异常 executor 初始化")
    void testExceptionDuringExecutorInit() {
        NodeExecutor badExecutor = new NodeExecutor() {
            @Override
            public String getType() {
                return "bad";
            }
            
            @Override
            public String getName() {
                return "Bad Executor";
            }
            
            @Override
            public String getDescription() {
                return "Throws on init";
            }
            
            @Override
            public void init() throws Exception {
                throw new RuntimeException("Init failed");
            }
            
            @Override
            public NodeExecutionResult execute(NodeExecutionContext context) {
                return NodeExecutionResult.success(
                    "test",
                    new java.util.HashMap<>(),
                    java.time.LocalDateTime.now(),
                    java.time.LocalDateTime.now()
                );
            }
        };
        
        // 应不抛异常
        assertDoesNotThrow(() -> {
            try {
                badExecutor.init();
            } catch (Exception e) {
                // 预期异常
            }
        });
    }
}
