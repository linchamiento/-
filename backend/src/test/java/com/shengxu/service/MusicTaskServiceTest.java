package com.shengxu.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.shengxu.dto.MusicDtos.CreateTask;
import com.shengxu.entity.CreditRecord;
import com.shengxu.entity.MusicLibrary;
import com.shengxu.entity.MusicTask;
import com.shengxu.entity.UserCredit;
import com.shengxu.mapper.CreditRecordMapper;
import com.shengxu.mapper.MusicLibraryMapper;
import com.shengxu.mapper.MusicTaskMapper;
import com.shengxu.mapper.UserCreditMapper;
import com.shengxu.utils.BusinessException;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MusicTaskServiceTest {
    private MusicTaskMapper tasks;
    private MusicLibraryMapper library;
    private UserCreditMapper credits;
    private CreditRecordMapper records;
    private SunoApiService suno;
    private TransactionTemplate tx;
    private MusicTaskService service;

    @BeforeAll
    static void initMybatisMeta() {
        var assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "test");
        TableInfoHelper.initTableInfo(assistant, MusicTask.class);
        TableInfoHelper.initTableInfo(assistant, UserCredit.class);
        TableInfoHelper.initTableInfo(assistant, CreditRecord.class);
        TableInfoHelper.initTableInfo(assistant, MusicLibrary.class);
    }

    @BeforeEach
    void setUp() {
        tasks = mock(MusicTaskMapper.class);
        library = mock(MusicLibraryMapper.class);
        credits = mock(UserCreditMapper.class);
        records = mock(CreditRecordMapper.class);
        suno = mock(SunoApiService.class);
        tx = new TransactionTemplate() {
            @Override
            public <T> T execute(TransactionCallback<T> action) {
                return action.doInTransaction(mock(TransactionStatus.class));
            }
        };
        when(suno.configured()).thenReturn(true);
        service = new MusicTaskService(tasks, library, credits, records, suno, tx);
    }

    private CreateTask taskRequest(String mood, String model, String sourceType) {
        return new CreateTask(
                "Neon rain synthwave", "Synthwave, Dreamy", mood, "AUTO", "中文",
                "AI", null, "Night Drive", null, model,
                50, 70, null, null, null, sourceType, false,
                null, null, null, null, null, null, null, false
        );
    }

    @Test
    void customTaskDefaultsNullMoodToEmptyString() {
        when(tasks.selectOne(any())).thenReturn(null);
        when(credits.deduct(10L, 10)).thenReturn(1);
        UserCredit credit = new UserCredit();
        credit.setBalance(90);
        when(credits.selectOne(any())).thenReturn(credit);

        MusicTask created = service.create(10L, "idem-1", taskRequest(null, "suno-v6", "CUSTOM"));
        assertEquals("", created.getMood());
        assertEquals("CUSTOM", created.getSourceType());
        verify(tasks).insert(any(MusicTask.class));
    }

    @Test
    void rejectsUnsupportedModelWithBadRequest() {
        when(tasks.selectOne(any())).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(10L, "idem-2", taskRequest(null, "unknown-model", "CUSTOM")));
        assertEquals(HttpStatus.BAD_REQUEST, ex.status());
        verifyNoInteractions(credits);
    }

    @Test
    void rejectsNegativePaginationSize() {
        BusinessException ex = assertThrows(BusinessException.class, () -> service.list(10L, 1, -1));
        assertEquals(HttpStatus.BAD_REQUEST, ex.status());
        verifyNoInteractions(tasks);
    }
}
