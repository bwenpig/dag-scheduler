package com.ben.dagscheduler.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

/**
 * DAG 执行器配置属性测试
 * 
 * @author Ben
 */
@DisplayName("DagExecutorProperties Tests")
class DagExecutorPropertiesTest {
    
    @Test
    @DisplayName("应创建默认配置")
    void testDefaultConfig() {
        DagExecutorProperties properties = new DagExecutorProperties();
        
        assertNotNull(properties.getPython());
        assertNotNull(properties.getRemote());
    }
    
    @Test
    @DisplayName("应使用默认 Python 配置")
    void testDefaultPythonConfig() {
        DagExecutorProperties properties = new DagExecutorProperties();
        
        assertEquals("python3", properties.getPython().getCommand());
        assertEquals(60000, properties.getPython().getTimeout());
    }
    
    @Test
    @DisplayName("应设置 Python 配置")
    void testSetPythonConfig() {
        DagExecutorProperties properties = new DagExecutorProperties();
        DagExecutorProperties.PythonProperties python = new DagExecutorProperties.PythonProperties();
        
        python.setCommand("/usr/bin/python3");
        python.setTimeout(90000);
        
        properties.setPython(python);
        
        assertEquals("/usr/bin/python3", properties.getPython().getCommand());
        assertEquals(90000, properties.getPython().getTimeout());
    }
    
    @Test
    @DisplayName("应使用默认远程配置")
    void testDefaultRemoteConfig() {
        DagExecutorProperties properties = new DagExecutorProperties();
        
        assertEquals(30000, properties.getRemote().getTimeout());
        assertEquals(3, properties.getRemote().getMaxRetries());
        assertNull(properties.getRemote().getApiKey());
        assertEquals(10, properties.getRemote().getConnectionPoolSize());
    }
    
    @Test
    @DisplayName("应设置远程配置")
    void testSetRemoteConfig() {
        DagExecutorProperties properties = new DagExecutorProperties();
        DagExecutorProperties.RemoteProperties remote = new DagExecutorProperties.RemoteProperties();
        
        remote.setTimeout(45000);
        remote.setMaxRetries(5);
        remote.setApiKey("test-api-key");
        remote.setConnectionPoolSize(20);
        
        properties.setRemote(remote);
        
        assertEquals(45000, remote.getTimeout());
        assertEquals(5, remote.getMaxRetries());
        assertEquals("test-api-key", remote.getApiKey());
        assertEquals(20, remote.getConnectionPoolSize());
    }
    
    @Test
    @DisplayName("应支持空 API Key")
    void testEmptyApiKey() {
        DagExecutorProperties properties = new DagExecutorProperties();
        
        properties.getRemote().setApiKey("");
        
        assertEquals("", properties.getRemote().getApiKey());
    }
    
    @Test
    @DisplayName("应支持 null API Key")
    void testNullApiKey() {
        DagExecutorProperties properties = new DagExecutorProperties();
        
        properties.getRemote().setApiKey(null);
        
        assertNull(properties.getRemote().getApiKey());
    }
    
    @Test
    @DisplayName("应支持自定义超时时间")
    void testCustomTimeout() {
        DagExecutorProperties properties = new DagExecutorProperties();
        
        properties.getPython().setTimeout(120000);
        properties.getRemote().setTimeout(60000);
        
        assertEquals(120000, properties.getPython().getTimeout());
        assertEquals(60000, properties.getRemote().getTimeout());
    }
    
    @Test
    @DisplayName("应支持自定义重试次数")
    void testCustomRetries() {
        DagExecutorProperties properties = new DagExecutorProperties();
        
        properties.getRemote().setMaxRetries(10);
        
        assertEquals(10, properties.getRemote().getMaxRetries());
    }
    
    @Test
    @DisplayName("应支持自定义连接池大小")
    void testConnectionPoolSize() {
        DagExecutorProperties properties = new DagExecutorProperties();
        
        properties.getRemote().setConnectionPoolSize(50);
        
        assertEquals(50, properties.getRemote().getConnectionPoolSize());
    }
}
