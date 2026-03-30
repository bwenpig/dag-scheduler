package com.ben.dagscheduler.annotation;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

/**
 * NodeComponent 注解测试
 * 
 * @author Ben
 */
@DisplayName("NodeComponent Annotation Tests")
class NodeComponentTest {
    
    @Test
    @DisplayName("应支持单类型 value")
    void testSingleTypeValue() throws Exception {
        SingleTypeExecutor executor = new SingleTypeExecutor();
        NodeComponent annotation = executor.getClass().getAnnotation(NodeComponent.class);
        
        assertNotNull(annotation);
        assertEquals("single_type", annotation.value());
        assertTrue(annotation.types().length == 0 || annotation.types().length == 0);
        assertEquals("Single Type Executor", annotation.name());
        assertTrue(annotation.enabled());
    }
    
    @Test
    @DisplayName("应支持多类型 types")
    void testMultiType() throws Exception {
        MultiTypeExecutor executor = new MultiTypeExecutor();
        NodeComponent annotation = executor.getClass().getAnnotation(NodeComponent.class);
        
        assertNotNull(annotation);
        assertEquals("primary_type", annotation.value());
        assertEquals(3, annotation.types().length);
        assertArrayEquals(new String[]{"type1", "type2", "type3"}, annotation.types());
        assertEquals("Multi Type Executor", annotation.name());
        assertTrue(annotation.enabled());
    }
    
    @Test
    @DisplayName("应支持禁用执行器")
    void testDisabledExecutor() throws Exception {
        DisabledExecutor executor = new DisabledExecutor();
        NodeComponent annotation = executor.getClass().getAnnotation(NodeComponent.class);
        
        assertNotNull(annotation);
        assertEquals("disabled_type", annotation.value());
        assertFalse(annotation.enabled());
    }
    
    @Test
    @DisplayName("应支持完整属性")
    void testFullAttributes() throws Exception {
        FullAttributeExecutor executor = new FullAttributeExecutor();
        NodeComponent annotation = executor.getClass().getAnnotation(NodeComponent.class);
        
        assertNotNull(annotation);
        assertEquals("full_type", annotation.value());
        assertEquals("Full Attribute Executor", annotation.name());
        assertEquals("This is a comprehensive test executor", annotation.description());
        assertTrue(annotation.enabled());
    }
    
    /**
     * 测试用单类型执行器
     */
    @NodeComponent(value = "single_type", name = "Single Type Executor")
    static class SingleTypeExecutor {
    }
    
    /**
     * 测试用多类型执行器
     */
    @NodeComponent(
        value = "primary_type",
        types = {"type1", "type2", "type3"},
        name = "Multi Type Executor"
    )
    static class MultiTypeExecutor {
    }
    
    /**
     * 测试用禁用执行器
     */
    @NodeComponent(value = "disabled_type", enabled = false)
    static class DisabledExecutor {
    }
    
    /**
     * 测试用完整属性执行器
     */
    @NodeComponent(
        value = "full_type",
        name = "Full Attribute Executor",
        description = "This is a comprehensive test executor",
        enabled = true
    )
    static class FullAttributeExecutor {
    }
}
