package com.ben.dagscheduler.spi;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

/**
 * 执行状态枚举测试
 * 
 * @author Ben
 */
@DisplayName("ExecutionStatus Tests")
class ExecutionStatusTest {
    
    @Test
    @DisplayName("应包含所有预期状态")
    void testAllStatuses() {
        ExecutionStatus[] expected = {
            ExecutionStatus.PENDING,
            ExecutionStatus.RUNNING,
            ExecutionStatus.SUCCESS,
            ExecutionStatus.FAILED,
            ExecutionStatus.CANCELLED,
            ExecutionStatus.TIMEOUT
        };
        
        ExecutionStatus[] actual = ExecutionStatus.values();
        
        assertEquals(expected.length, actual.length);
        assertArrayEquals(expected, actual);
    }
    
    @Test
    @DisplayName("应正确返回状态名称")
    void testValueOf() {
        assertEquals(ExecutionStatus.SUCCESS, ExecutionStatus.valueOf("SUCCESS"));
        assertEquals(ExecutionStatus.FAILED, ExecutionStatus.valueOf("FAILED"));
        assertEquals(ExecutionStatus.PENDING, ExecutionStatus.valueOf("PENDING"));
        assertEquals(ExecutionStatus.RUNNING, ExecutionStatus.valueOf("RUNNING"));
        assertEquals(ExecutionStatus.CANCELLED, ExecutionStatus.valueOf("CANCELLED"));
        assertEquals(ExecutionStatus.TIMEOUT, ExecutionStatus.valueOf("TIMEOUT"));
    }
}
