package com.ben.dagscheduler.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;
import java.util.HashMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import com.ben.dagscheduler.service.ExecutorRegistrationService;
import com.ben.dagscheduler.registry.ExecutorRegistry;
import com.ben.dagscheduler.spi.NodeExecutor;
import com.ben.dagscheduler.spi.NodeExecutionContext;
import com.ben.dagscheduler.spi.NodeExecutionResult;

/**
 * 执行器 Controller 测试
 * 
 * @author Ben
 */
@DisplayName("ExecutorController Tests")
class ExecutorControllerTest {
    
    private ExecutorRegistry registry;
    private ExecutorRegistrationService service;
    private ExecutorController controller;
    
    @BeforeEach
    void setUp() {
        registry = new ExecutorRegistry();
        service = new ExecutorRegistrationService(registry);
        controller = new ExecutorController(service);
    }
    
    @Test
    @DisplayName("应获取所有执行器")
    void testGetAllExecutors() {
        registry.register(createTestExecutor("test1", "Test 1"));
        registry.register(createTestExecutor("test2", "Test 2"));
        
        ResponseEntity<Map<String, Object>> response = controller.getAllExecutors();
        
        assertEquals(200, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals(2, body.get("total"));
        assertTrue(((Map<?, ?>) body.get("executors")).containsKey("test1"));
        assertTrue(((Map<?, ?>) body.get("executors")).containsKey("test2"));
    }
    
    @Test
    @DisplayName("应获取特定执行器")
    void testGetExecutor() {
        registry.register(createTestExecutor("test", "Test Executor"));
        
        ResponseEntity<Map<String, Object>> response = controller.getExecutor("test");
        
        assertEquals(200, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals("test", body.get("type"));
        assertEquals("Test Executor", body.get("name"));
        assertTrue((Boolean) body.get("enabled"));
    }
    
    @Test
    @DisplayName("应返回 404 当执行器不存在")
    void testGetNonExistentExecutor() {
        ResponseEntity<Map<String, Object>> response = controller.getExecutor("non-existent");
        
        assertEquals(404, response.getStatusCodeValue());
    }
    
    @Test
    @DisplayName("应禁用执行器")
    void testDisableExecutor() {
        registry.register(createTestExecutor("test", "Test Executor"));
        
        ResponseEntity<Map<String, Object>> response = controller.disableExecutor("test");
        
        assertEquals(200, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertTrue((Boolean) body.get("success"));
        
        // 验证已禁用
        ResponseEntity<Map<String, Object>> getResponse = controller.getExecutor("test");
        Map<String, Object> getBody = getResponse.getBody();
        assertFalse((Boolean) getBody.get("enabled"));
    }
    
    @Test
    @DisplayName("应启用执行器")
    void testEnableExecutor() {
        registry.register(createTestExecutor("test", "Test Executor"));
        service.disableExecutor("test");
        
        ResponseEntity<Map<String, Object>> response = controller.enableExecutor("test");
        
        assertEquals(200, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertTrue((Boolean) body.get("success"));
        
        // 验证已启用
        ResponseEntity<Map<String, Object>> getResponse = controller.getExecutor("test");
        Map<String, Object> getBody = getResponse.getBody();
        assertTrue((Boolean) getBody.get("enabled"));
    }
    
    @Test
    @DisplayName("应注销执行器")
    void testUnregisterExecutor() {
        registry.register(createTestExecutor("test", "Test Executor"));
        
        ResponseEntity<Map<String, Object>> response = controller.unregisterExecutor("test");
        
        assertEquals(200, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertTrue((Boolean) body.get("success"));
        
        // 验证已注销
        ResponseEntity<Map<String, Object>> getResponse = controller.getExecutor("test");
        assertEquals(404, getResponse.getStatusCodeValue());
    }
    
    @Test
    @DisplayName("应获取注册类型列表")
    void testGetRegisteredTypes() {
        registry.register(createTestExecutor("type1", "Type 1"));
        registry.register(createTestExecutor("type2", "Type 2"));
        registry.register(createTestExecutor("type3", "Type 3"));
        
        ResponseEntity<Map<String, Object>> response = controller.getRegisteredTypes();
        
        assertEquals(200, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals(3, body.get("count"));
        
        @SuppressWarnings("unchecked")
        java.util.Set<String> types = (java.util.Set<String>) body.get("types");
        assertTrue(types.contains("type1"));
        assertTrue(types.contains("type2"));
        assertTrue(types.contains("type3"));
    }
    
    @Test
    @DisplayName("应处理禁用不存在的执行器")
    void testDisableNonExistent() {
        ResponseEntity<Map<String, Object>> response = controller.disableExecutor("non-existent");
        
        assertEquals(400, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertFalse((Boolean) body.get("success"));
    }
    
    @Test
    @DisplayName("应处理启用不存在的执行器")
    void testEnableNonExistent() {
        ResponseEntity<Map<String, Object>> response = controller.enableExecutor("non-existent");
        
        assertEquals(400, response.getStatusCodeValue());
    }
    
    @Test
    @DisplayName("应处理注销不存在的执行器")
    void testUnregisterNonExistent() {
        ResponseEntity<Map<String, Object>> response = controller.unregisterExecutor("non-existent");
        
        assertEquals(400, response.getStatusCodeValue());
    }
    
    @Test
    @DisplayName("应返回空列表当无执行器")
    void testEmptyExecutors() {
        ResponseEntity<Map<String, Object>> response = controller.getAllExecutors();
        
        assertEquals(200, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals(0, body.get("total"));
        assertTrue(((Map<?, ?>) body.get("executors")).isEmpty());
    }
    
    // ==================== P0 核心功能测试 ====================
    
    @Test
    @DisplayName("P0-4: 应返回所有执行器列表")
    void testGetAllExecutorsP0() throws Exception {
        registry.register(createTestExecutor("test1", "Test 1"));
        registry.register(createTestExecutor("test2", "Test 2"));
        
        ResponseEntity<Map<String, Object>> response = controller.getAllExecutors();
        
        assertEquals(200, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals(2, body.get("total"));
        assertTrue(((Map<?, ?>) body.get("executors")).containsKey("test1"));
        assertTrue(((Map<?, ?>) body.get("executors")).containsKey("test2"));
    }
    
    @Test
    @DisplayName("P0-4: 应禁用执行器")
    void testDisableExecutorP0() throws Exception {
        registry.register(createTestExecutor("test", "Test Executor"));
        
        ResponseEntity<Map<String, Object>> response = controller.disableExecutor("test");
        
        assertEquals(200, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertTrue((Boolean) body.get("success"));
        
        // 验证已禁用
        ResponseEntity<Map<String, Object>> getResponse = controller.getExecutor("test");
        Map<String, Object> getBody = getResponse.getBody();
        assertFalse((Boolean) getBody.get("enabled"));
    }
    
    @Test
    @DisplayName("P0-4: 应启用执行器")
    void testEnableExecutorP0() throws Exception {
        registry.register(createTestExecutor("test", "Test Executor"));
        service.disableExecutor("test");
        
        ResponseEntity<Map<String, Object>> response = controller.enableExecutor("test");
        
        assertEquals(200, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertTrue((Boolean) body.get("success"));
        
        // 验证已启用
        ResponseEntity<Map<String, Object>> getResponse = controller.getExecutor("test");
        Map<String, Object> getBody = getResponse.getBody();
        assertTrue((Boolean) getBody.get("enabled"));
    }
    
    @Test
    @DisplayName("P0-4: 应获取执行器类型列表")
    void testGetRegisteredTypesP0() throws Exception {
        registry.register(createTestExecutor("type1", "Type 1"));
        registry.register(createTestExecutor("type2", "Type 2"));
        registry.register(createTestExecutor("type3", "Type 3"));
        
        ResponseEntity<Map<String, Object>> response = controller.getRegisteredTypes();
        
        assertEquals(200, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals(3, body.get("count"));
        
        @SuppressWarnings("unchecked")
        java.util.Set<String> types = (java.util.Set<String>) body.get("types");
        assertTrue(types.contains("type1"));
        assertTrue(types.contains("type2"));
        assertTrue(types.contains("type3"));
    }
    
    @Test
    @DisplayName("P0-边界：应处理不存在的执行器获取")
    void testGetNonExistentExecutorP0() {
        ResponseEntity<Map<String, Object>> response = controller.getExecutor("non-existent");
        
        assertEquals(404, response.getStatusCodeValue());
    }
    
    @Test
    @DisplayName("P0-边界：应处理禁用不存在的执行器")
    void testDisableNonExistentP0() {
        ResponseEntity<Map<String, Object>> response = controller.disableExecutor("non-existent");
        
        assertEquals(400, response.getStatusCodeValue());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertFalse((Boolean) body.get("success"));
    }
    
    @Test
    @DisplayName("P0-边界：应处理启用不存在的执行器")
    void testEnableNonExistentP0() {
        ResponseEntity<Map<String, Object>> response = controller.enableExecutor("non-existent");
        
        assertEquals(400, response.getStatusCodeValue());
    }
    
    @Test
    @DisplayName("P0-边界：应处理注销不存在的执行器")
    void testUnregisterNonExistentP0() {
        ResponseEntity<Map<String, Object>> response = controller.unregisterExecutor("non-existent");
        
        assertEquals(400, response.getStatusCodeValue());
    }
    
    /**
     * 创建测试执行器
     */
    private NodeExecutor createTestExecutor(String type, String name) {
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
}
