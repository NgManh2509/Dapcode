package com.dapcode.backend_core.service.submission;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class SubmissionOutputMatcherTest {

    private SubmissionServiceImpl submissionService;

    @BeforeEach
    void setUp() {
        submissionService = new SubmissionServiceImpl(
                null, null, null, null, null, mock(SubmissionStreamManager.class), null);
    }

    private boolean match(String actual, String expected) {
        return Boolean.TRUE.equals(
                ReflectionTestUtils.invokeMethod(submissionService, "isOutputMatched", actual, expected));
    }

    @Test
    @DisplayName("1. Chấm điểm: Khớp chính xác khoảng trắng, giá trị rỗng, số thực (1e-5) và mảng 2D không thứ tự")
    void testIsOutputMatchedEdgeCases() {
        assertTrue(match(" [1, 2, 3]\r\n", "[1,2,3]\n"));
        assertTrue(match("None", "[]"));
        assertTrue(match("null", ""));
        assertTrue(match("3.141592", "3.141598"));
        assertTrue(match("[[1,2],[3,4]]", "[[4,3],[2,1]]"));
        assertFalse(match("[1, 2]", "[1, 3]"));
    }

    @Test
    @DisplayName("2. Nhận diện ngôn ngữ: Tự động phân biệt Python (71), C++ (54) và Java (62)")
    void testResolveLanguageId() {
        int pyId = ReflectionTestUtils.invokeMethod(
                submissionService, "resolveLanguageId", 71, "class Solution:\n    def twoSum(self, nums, target):");
        int cppId = ReflectionTestUtils.invokeMethod(
                submissionService, "resolveLanguageId", 71, "#include <vector>\nclass Solution { public: };");
        int javaId = ReflectionTestUtils.invokeMethod(
                submissionService, "resolveLanguageId", 71, "public class Solution { public int[] twoSum() {} }");

        assertEquals(71, pyId);
        assertEquals(54, cppId);
        assertEquals(62, javaId);
    }
}
