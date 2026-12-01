package com.shengxu.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shengxu.entity.MusicComment;
import com.shengxu.entity.MusicLibrary;
import com.shengxu.entity.User;
import com.shengxu.mapper.MusicCommentMapper;
import com.shengxu.mapper.MusicLibraryMapper;
import com.shengxu.mapper.MusicShareMapper;
import com.shengxu.mapper.UserMapper;
import com.shengxu.utils.BusinessException;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MusicLibraryServiceTest {
    private MusicLibraryMapper library;
    private MusicCommentMapper comments;
    private MusicShareMapper shares;
    private UserMapper users;
    private MusicLibraryService service;

    @BeforeAll
    static void initMybatisMeta() {
        var assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "test");
        TableInfoHelper.initTableInfo(assistant, MusicLibrary.class);
        TableInfoHelper.initTableInfo(assistant, MusicComment.class);
        TableInfoHelper.initTableInfo(assistant, User.class);
    }

    @BeforeEach
    void setUp() {
        library = mock(MusicLibraryMapper.class);
        comments = mock(MusicCommentMapper.class);
        shares = mock(MusicShareMapper.class);
        users = mock(UserMapper.class);
        service = new MusicLibraryService(library, comments, shares, users);
    }

    @Test
    void rejectsNegativePageSizeOnListAndComments() {
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(BusinessException.class, () -> service.list(1L, null, "all", 1, -1)).status());
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(BusinessException.class, () -> service.commentList(1L, 10L, 1, 0)).status());
        verifyNoInteractions(library, comments);
    }

    @Test
    void ssrfAllowlistBlocksDisallowedHostsAndSchemes() {
        assertTrue(service.allowed("cdn1.suno.ai"));
        assertTrue(service.allowed("suno-api.io"));
        assertFalse(service.allowed("169.254.169.254"));
        assertFalse(service.allowed("localhost"));
        assertFalse(service.allowed("evil-suno.com"));

        assertThrows(BusinessException.class,
                () -> service.validateRemoteUri(URI.create("http://cdn1.suno.ai/test.mp3")));
        assertThrows(BusinessException.class,
                () -> service.validateRemoteUri(URI.create("https://127.0.0.1/internal")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void commentListBatchFetchesAuthorsWithoutNPlusOne() {
        MusicLibrary ownedTrack = new MusicLibrary();
        ownedTrack.setId(55L);
        ownedTrack.setUserId(1L);
        ownedTrack.setDeleted(0);
        when(library.selectById(55L)).thenReturn(ownedTrack);

        MusicComment c1 = new MusicComment();
        c1.setId(101L); c1.setMusicLibraryId(55L); c1.setUserId(1L); c1.setContent("Great"); c1.setCreatedAt(LocalDateTime.now());
        MusicComment c2 = new MusicComment();
        c2.setId(102L); c2.setMusicLibraryId(55L); c2.setUserId(2L); c2.setContent("Nice"); c2.setCreatedAt(LocalDateTime.now());

        when(comments.selectPage(any(Page.class), any())).thenAnswer(call -> {
            Page<MusicComment> page = call.getArgument(0);
            return page.setRecords(List.of(c1, c2)).setTotal(2);
        });

        User u1 = new User(); u1.setId(1L); u1.setUsername("Alice");
        User u2 = new User(); u2.setId(2L); u2.setUsername("Bob");
        when(users.selectBatchIds(any())).thenReturn(List.of(u1, u2));

        var result = service.commentList(1L, 55L, 1, 20);
        assertEquals(2, result.items().size());
        assertEquals("Alice", result.items().get(0).username());
        assertEquals("Bob", result.items().get(1).username());
        verify(users, times(1)).selectBatchIds(any());
        verify(users, never()).selectById(any());
    }
}
