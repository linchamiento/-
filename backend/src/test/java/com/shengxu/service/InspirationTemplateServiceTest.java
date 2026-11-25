package com.shengxu.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shengxu.dto.InspirationTemplateDtos.TemplateRequest;
import com.shengxu.entity.InspirationTemplate;
import com.shengxu.mapper.InspirationTemplateMapper;
import com.shengxu.utils.BusinessException;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class InspirationTemplateServiceTest {
    private InspirationTemplateMapper mapper;
    private InspirationTemplateService service;

    @BeforeAll
    static void initializeTableMetadata() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"), InspirationTemplate.class);
    }

    @BeforeEach
    void setUp() {
        mapper = mock(InspirationTemplateMapper.class);
        service = new InspirationTemplateService(mapper);
    }

    private TemplateRequest request(String model) {
        return new TemplateRequest("  Coast  ", "  Summer song  ", " Pop ", " Happy ", model);
    }

    @Test
    void createsOnlyForAuthenticatedOwnerAndNormalizesFields() {
        when(mapper.insert(any(InspirationTemplate.class))).thenAnswer(call -> {
            InspirationTemplate row = call.getArgument(0);
            assertEquals(11L, row.getUserId());
            assertNotNull(row.getId());
            assertNotNull(row.getCreatedAt());
            return 1;
        });
        var result = service.create(11L, request(null));
        assertEquals("Coast", result.title());
        assertEquals("Summer song", result.prompt());
        assertEquals("Pop", result.style());
        assertEquals("Happy", result.mood());
        assertEquals("suno-v6", result.model());
    }

    @Test
    void rejectsUnknownModelWithoutWriting() {
        BusinessException exception = assertThrows(BusinessException.class, () -> service.create(11L, request("other")));
        assertEquals(HttpStatus.BAD_REQUEST, exception.status());
        verifyNoInteractions(mapper);
    }

    @Test
    @SuppressWarnings("unchecked")
    void keepsSearchOrConditionsInsideOwnerScopeAndCapsPageSize() {
        when(mapper.selectPage(any(Page.class), any())).thenAnswer(call -> {
            Page<InspirationTemplate> page = call.getArgument(0);
            LambdaQueryWrapper<InspirationTemplate> query = call.getArgument(1);
            String sql = query.getSqlSegment();
            assertTrue(sql.contains("user_id ="));
            assertTrue(sql.contains("AND (title LIKE"));
            assertTrue(sql.contains("OR prompt LIKE"));
            assertTrue(sql.contains("ORDER BY updated_at DESC,id DESC"));
            assertTrue(query.getParamNameValuePairs().containsValue(11L));
            assertTrue(query.getParamNameValuePairs().containsValue("Pop"));
            assertTrue(query.getParamNameValuePairs().containsValue("Happy"));
            assertEquals(50, page.getSize());
            return page.setRecords(List.of()).setTotal(0);
        });
        var result = service.list(11L, "Coast", "Pop", "Happy", 1, 100);
        assertEquals(50, result.pageSize());
        assertTrue(result.items().isEmpty());
    }

    @Test
    void rejectsInvalidPaginationAndOversizedSearch() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(BusinessException.class, () -> service.list(11L, null, null, null, 0, 12)).status());
        assertThrows(BusinessException.class, () -> service.list(11L, null, null, null, 1, 0));
        assertThrows(BusinessException.class, () -> service.list(11L, "x".repeat(201), null, null, 1, 12));
        verifyNoInteractions(mapper);
    }

    @Test
    void cannotUpdateAnotherUsersTemplate() {
        when(mapper.selectOne(any())).thenAnswer(call -> {
            LambdaQueryWrapper<InspirationTemplate> query = call.getArgument(0);
            query.getSqlSegment();
            assertTrue(query.getParamNameValuePairs().containsValue(22L));
            assertTrue(query.getParamNameValuePairs().containsValue(99L));
            return null;
        });
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(BusinessException.class, () -> service.update(22L, 99L, request("suno-v6"))).status());
        verify(mapper, never()).update(any(InspirationTemplate.class), any());
    }

    @Test
    void updatesOwnedTemplateWithoutChangingOwnerOrCreationTime() {
        InspirationTemplate row = new InspirationTemplate();
        row.setId(99L); row.setUserId(11L); row.setCreatedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        when(mapper.selectOne(any())).thenReturn(row);
        when(mapper.update(any(InspirationTemplate.class), any())).thenReturn(1);
        var result = service.update(11L, 99L, request("suno-v6-mini"));
        assertEquals("suno-v6-mini", result.model());
        assertEquals(11L, row.getUserId());
        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), result.createdAt());
        assertNotNull(result.updatedAt());
    }

    @Test
    void deleteAlwaysIncludesOwnerAndReturns404ForMissingOrForeignRow() {
        when(mapper.delete(any(LambdaQueryWrapper.class))).thenAnswer(call -> {
            LambdaQueryWrapper<InspirationTemplate> query = call.getArgument(0);
            String sql = query.getSqlSegment();
            assertTrue(sql.contains("user_id ="));
            assertTrue(query.getParamNameValuePairs().containsValue(22L));
            assertTrue(query.getParamNameValuePairs().containsValue(99L));
            return 0;
        });
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(BusinessException.class, () -> service.delete(22L, 99L)).status());
    }
}
