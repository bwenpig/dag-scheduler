package com.ben.dagscheduler.registry;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;
import com.ben.dagscheduler.spi.ExecutionStatus;

/**
 * 执行器注册中心测试
 * 
 * @author Ben
 */
@DisplayName("ExecutorRegistry Tests")
class ExecutorRegistryTest {
    
    private ExecutorRegistry registry;
    
    @BeforeEach
    void setUp() {
        registry = new ExecutorRegistry();
    }
    
    @Test
    @DisplayName("应成功注册执行器")
    void testRegister() {
        NodeExecutor executor = createMockExecutor("test-type", "Test Executor");
        
        registry.register(executor);
        
        assertTrue(registry.hasExecutor("test-type"));
        assertEquals(1, registry.size());
        assertSame(executor, registry.getExecutor("test-type"));
    }
    
    @Test
    @DisplayName("应拒绝注册 null 执行器")
    void testRegisterNull() {
        // 注意：register 方法会先访问 executor.getType()，所以会抛出 NullPointerException
        // 这是合理的，因为 null 不是有效的执行器
        assertThrows(NullPointerException.class, () -> {
            registry.register(null);
        });
    }
    
    @Test
    @DisplayName("应拒绝注册空类型的执行器")
    void testRegisterEmptyType() {
        NodeExecutor executor = createMockExecutor("", "Empty Type");
        
        assertThrows(IllegalArgumentException.class, () -> {
            registry.register(executor);
        });
    }
    
    @Test
    @DisplayName("应允许重复注册同一类型（不覆盖）")
    void testRegisterDuplicate() {
        NodeExecutor executor1 = createMockExecutor("test-type", "Executor 1");
        NodeExecutor executor2 = createMockExecutor("test-type", "Executor 2");
        
        registry.register(executor1);
        registry.register(executor2);
        
        assertEquals(1, registry.size());
        assertSame(executor1, registry.getExecutor("test-type"));
    }
    
    @Test
    @DisplayName("应成功注销执行器")
    void testUnregister() {
        NodeExecutor executor = createMockExecutor("test-type", "Test Executor");
        registry.register(executor);
        
        NodeExecutor removed = registry.unregister("test-type");
        
        assertNotNull(removed);
        assertSame(executor, removed);
        assertFalse(registry.hasExecutor("test-type"));
        assertEquals(0, registry.size());
    }
    
    @Test
    @DisplayName("应返回 null 当注销不存在的执行器")
    void testUnregisterNonExistent() {
        NodeExecutor removed = registry.unregister("non-existent");
        
        assertNull(removed);
        assertEquals(0, registry.size());
    }
    
    @Test
    @DisplayName("应返回 null 当获取不存在的执行器")
    void testGetNonExistent() {
        NodeExecutor executor = registry.getExecutor("non-existent");
        
        assertNull(executor);
    }
    
    @Test
    @DisplayName("应通过 Optional 获取执行器")
    void testGetExecutorOptional() {
        NodeExecutor executor = createMockExecutor("test-type", "Test Executor");
        registry.register(executor);
        
        Optional<NodeExecutor> result = registry.getExecutorOptional("test-type");
        
        assertTrue(result.isPresent());
        assertSame(executor, result.get());
        
        Optional<NodeExecutor> notFound = registry.getExecutorOptional("non-existent");
        assertFalse(notFound.isPresent());
    }
    
    @Test
    @DisplayName("应返回所有已注册类型")
    void testGetRegisteredTypes() {
        registry.register(createMockExecutor("type1", "Executor 1"));
        registry.register(createMockExecutor("type2", "Executor 2"));
        registry.register(createMockExecutor("type3", "Executor 3"));
        
        Set<String> types = registry.getRegisteredTypes();
        
        assertEquals(3, types.size());
        assertTrue(types.contains("type1"));
        assertTrue(types.contains("type2"));
        assertTrue(types.contains("type3"));
    }
    
    @Test
    @DisplayName("应返回执行器信息")
    void testGetExecutorInfos() {
        registry.register(createMockExecutor("test-type", "Test Executor"));
        
        Map<String, ExecutorRegistry.ExecutorInfo> infos = registry.getExecutorInfos();
        
        assertEquals(1, infos.size());
        assertTrue(infos.containsKey("test-type"));
        
        ExecutorRegistry.ExecutorInfo info = infos.get("test-type");
        assertEquals("test-type", info.getType());
        assertEquals("Test Executor", info.getName());
        assertTrue(info.isEnabled());
    }
    
    @Test
    @DisplayName("应清空所有注册")
    void testClear() {
        registry.register(createMockExecutor("type1", "Executor 1"));
        registry.register(createMockExecutor("type2", "Executor 2"));
        
        registry.clear();
        
        assertEquals(0, registry.size());
        assertTrue(registry.getRegisteredTypes().isEmpty());
    }
    
    @Test
    @DisplayName("应线程安全地注册执行器")
    void testConcurrentRegister() throws InterruptedException {
        int threadCount = 10;
        Thread[] threads = new Thread[threadCount];
        
        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            threads[i] = new Thread(() -> {
                NodeExecutor executor = createMockExecutor("type-" + index, "Executor " + index);
                registry.register(executor);
            });
            threads[i].start();
        }
        
        for (Thread thread : threads) {
            thread.join();
        }
        
        assertEquals(threadCount, registry.size());
    }
    
    /**
     * 创建模拟执行器
     */
    private NodeExecutor createMockExecutor(String type, String name) {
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
    
    // ==================== 补充测试 ====================
    
    @Test
    @DisplayName("应处理 null 执行器")
    void testRegisterNullExecutor() {
        ExecutorRegistry registry = new ExecutorRegistry();
        
        // 应抛 NullPointerException
        assertThrows(NullPointerException.class, () -> {
            registry.register((NodeExecutor) null);
        });
    }
    
    @Test
    @DisplayName("应处理执行器销毁异常")
    void testDestroyExecutorWithException() {
        ExecutorRegistry registry = new ExecutorRegistry();
        
        NodeExecutor executorWithDestroyException = new NodeExecutor() {
            @Override
            public String getType() {
                return "bad-destroy";
            }
            
            @Override
            public String getName() {
                return "Bad Destroy Executor";
            }
            
            @Override
            public String getDescription() {
                return "Throws on destroy";
            }
            
            @Override
            public void destroy() throws Exception {
                throw new RuntimeException("Destroy failed");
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
        
        registry.register(executorWithDestroyException);
        assertDoesNotThrow(() -> registry.unregister("bad-destroy"));
    }
    
    @Test
    @DisplayName("应返回 null 当获取不存在的执行器")
    void testGetNonExistentExecutor() {
        ExecutorRegistry registry = new ExecutorRegistry();
        
        NodeExecutor executor = registry.getExecutor("non-existent");
        
        assertNull(executor);
    }
    
    @Test
    @DisplayName("应生成 ExecutorInfo 字符串")
    void testExecutorInfoToString() {
        ExecutorRegistry.ExecutorInfo info = new ExecutorRegistry.ExecutorInfo(
            "test-type", "Test Name", "Test Desc", "TestClass", true
        );
        
        String str = info.toString();
        
        assertNotNull(str);
        assertTrue(str.contains("test-type"));
        assertTrue(str.contains("Test Name"));
    }
}
