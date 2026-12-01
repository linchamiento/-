package com.shengxu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shengxu.dto.MusicDtos.*;
import com.shengxu.entity.MusicComment;
import com.shengxu.entity.MusicLibrary;
import com.shengxu.entity.MusicShare;
import com.shengxu.entity.User;
import com.shengxu.mapper.MusicCommentMapper;
import com.shengxu.mapper.MusicLibraryMapper;
import com.shengxu.mapper.MusicShareMapper;
import com.shengxu.mapper.UserMapper;
import com.shengxu.utils.BusinessException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MusicLibraryService {
    private static final int MAX_REDIRECTS = 3;
    private final MusicLibraryMapper library;
    private final MusicCommentMapper comments;
    private final MusicShareMapper shares;
    private final UserMapper users;

    public MusicLibraryService(MusicLibraryMapper library,
                               MusicCommentMapper comments,
                               MusicShareMapper shares,
                               UserMapper users) {
        this.library = library;
        this.comments = comments;
        this.shares = shares;
        this.users = users;
    }

    public PageView<TrackView> list(Long uid, String q, String filter, long page, long size) {
        validatePagination(page, size);
        var w = new LambdaQueryWrapper<MusicLibrary>()
                .eq(MusicLibrary::getUserId, uid)
                .eq(MusicLibrary::getDeleted, 0);
        if (q != null && !q.isBlank()) {
            String term = q.trim();
            w.and(x -> x.like(MusicLibrary::getTitle, term).or().like(MusicLibrary::getStyleTags, term));
        }
        String normalized = filter == null ? "all" : filter.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "favorite" -> w.eq(MusicLibrary::getFavorite, 1);
            case "generated" -> w.eq(MusicLibrary::getSourceType, "GENERATED");
            case "upload" -> w.eq(MusicLibrary::getSourceType, "UPLOAD");
            case "remix", "cover" -> w.eq(MusicLibrary::getSourceType, "REMIX");
            case "all", "" -> {}
            default -> throw new BusinessException(HttpStatus.BAD_REQUEST, "不支持的音乐库筛选");
        }
        w.orderByDesc(MusicLibrary::getCreatedAt);
        IPage<MusicLibrary> p = library.selectPage(new Page<>(page, Math.min(size, 50)), w);
        return new PageView<>(p.getRecords().stream().map(MusicLibraryService::view).toList(),
                p.getTotal(), p.getCurrent(), p.getSize());
    }

    public TrackView get(Long uid, Long id) {
        return view(owned(uid, id));
    }

    public void delete(Long uid, Long id) {
        MusicLibrary m = owned(uid, id);
        m.setDeleted(1);
        library.updateById(m);
    }

    public TrackView favorite(Long uid, Long id, Boolean value) {
        MusicLibrary m = owned(uid, id);
        m.setFavorite(Boolean.TRUE.equals(value) ? 1 : 0);
        library.updateById(m);
        return view(m);
    }

    public PageView<CommentView> commentList(Long uid, Long id, long page, long size) {
        validatePagination(page, size);
        owned(uid, id);
        var w = new LambdaQueryWrapper<MusicComment>()
                .eq(MusicComment::getMusicLibraryId, id)
                .orderByDesc(MusicComment::getCreatedAt);
        IPage<MusicComment> p = comments.selectPage(new Page<>(page, Math.min(size, 50)), w);
        List<MusicComment> records = p.getRecords();
        if (records.isEmpty()) {
            return new PageView<>(List.of(), p.getTotal(), p.getCurrent(), p.getSize());
        }
        Set<Long> userIds = records.stream().map(MusicComment::getUserId).collect(Collectors.toSet());
        Map<Long, User> authorMap = users.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
        var items = records.stream().map(c -> {
            User u = authorMap.get(c.getUserId());
            return new CommentView(c.getId(), id, c.getUserId(),
                    u == null ? "用户" : u.getUsername(),
                    c.getContent(), c.getCreatedAt(), c.getUserId().equals(uid));
        }).toList();
        return new PageView<>(items, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public CommentView addComment(Long uid, Long id, CommentRequest in) {
        owned(uid, id);
        String content = in.content().trim();
        if (content.isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "评论不能为空");
        }
        MusicComment c = new MusicComment();
        c.setId(IdWorker.getId());
        c.setMusicLibraryId(id);
        c.setUserId(uid);
        c.setContent(content);
        c.setCreatedAt(LocalDateTime.now());
        c.setUpdatedAt(c.getCreatedAt());
        comments.insert(c);
        User u = users.selectById(uid);
        return new CommentView(c.getId(), id, uid, u == null ? "用户" : u.getUsername(), content, c.getCreatedAt(), true);
    }

    public void deleteComment(Long uid, Long id, Long commentId) {
        owned(uid, id);
        MusicComment c = comments.selectById(commentId);
        if (c == null || !c.getMusicLibraryId().equals(id)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "评论不存在");
        }
        if (!c.getUserId().equals(uid)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "只能删除自己的评论");
        }
        comments.deleteById(commentId);
    }

    public ShareView createShare(Long uid, Long id) {
        MusicLibrary m = owned(uid, id);
        if (!"SUCCESS".equalsIgnoreCase(m.getStatus()) || m.getAudioUrl() == null || m.getAudioUrl().isBlank()) {
            throw new BusinessException(HttpStatus.CONFLICT, "作品尚未生成完成");
        }
        MusicShare s = new MusicShare();
        s.setId(IdWorker.getId());
        s.setMusicLibraryId(id);
        s.setUserId(uid);
        s.setToken(UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", ""));
        s.setExpiresAt(LocalDateTime.now().plusDays(7));
        s.setAccessCount(0);
        shares.insert(s);
        return new ShareView(s.getToken(), s.getExpiresAt());
    }

    public SharedTrackView shared(String token) {
        MusicShare s = shares.selectOne(new LambdaQueryWrapper<MusicShare>().eq(MusicShare::getToken, token));
        if (s == null || s.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "分享链接已失效");
        }
        MusicLibrary m = library.selectById(s.getMusicLibraryId());
        if (m == null || Integer.valueOf(1).equals(m.getDeleted())
                || !"SUCCESS".equalsIgnoreCase(m.getStatus()) || m.getAudioUrl() == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "作品不存在");
        }
        shares.incrementAccess(s.getId());
        User u = users.selectById(s.getUserId());
        return new SharedTrackView(m.getId(), m.getTitle(), u == null ? "创作者" : u.getUsername(),
                m.getAudioUrl(), m.getCoverUrl(), m.getStyleTags(), m.getDuration(),
                m.getModelVersion(), m.getCreatedAt());
    }

    public void download(Long uid, Long id, HttpServletResponse response) {
        MusicLibrary m = owned(uid, id);
        if (m.getAudioUrl() == null) {
            throw new BusinessException(HttpStatus.CONFLICT, "作品尚未生成完成");
        }
        HttpURLConnection conn = null;
        try {
            URI current = URI.create(m.getAudioUrl());
            for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
                validateRemoteUri(current);
                conn = (HttpURLConnection) current.toURL().openConnection();
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(10_000);
                conn.setReadTimeout(30_000);
                int status = conn.getResponseCode();
                if (status == HttpURLConnection.HTTP_MOVED_PERM
                        || status == HttpURLConnection.HTTP_MOVED_TEMP
                        || status == HttpURLConnection.HTTP_SEE_OTHER
                        || status == 307 || status == 308) {
                    String location = conn.getHeaderField("Location");
                    conn.disconnect();
                    conn = null;
                    if (location == null || location.isBlank() || hop == MAX_REDIRECTS) {
                        throw new BusinessException(HttpStatus.BAD_GATEWAY, "音频跳转地址无效");
                    }
                    current = current.resolve(location);
                    continue;
                }
                if (status < 200 || status >= 300) {
                    throw new BusinessException(HttpStatus.BAD_GATEWAY, "音频下载失败");
                }
                response.setContentType("audio/mpeg");
                response.setHeader("Content-Disposition", "attachment; filename=\"shengxu-" + m.getId() + ".mp3\"");
                try (InputStream in = conn.getInputStream()) {
                    StreamUtils.copy(in, response.getOutputStream());
                }
                return;
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "音频下载失败");
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    void validateRemoteUri(URI uri) {
        if (uri == null || !"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || !allowed(uri.getHost())) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "音频地址不在允许范围内");
        }
        try {
            InetAddress[] addresses = InetAddress.getAllByName(uri.getHost());
            if (addresses.length == 0) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, "音频地址无法解析");
            }
            for (InetAddress addr : addresses) {
                if (addr.isAnyLocalAddress() || addr.isLoopbackAddress() || addr.isLinkLocalAddress()
                        || addr.isSiteLocalAddress() || addr.isMulticastAddress()) {
                    throw new BusinessException(HttpStatus.BAD_GATEWAY, "音频地址解析到受限网络");
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "音频地址解析失败");
        }
    }

    boolean allowed(String host) {
        String h = host.toLowerCase(Locale.ROOT);
        return h.equals("suno-api.io") || h.endsWith(".suno-api.io")
                || h.equals("suno.com") || h.endsWith(".suno.com")
                || h.equals("suno.ai") || h.endsWith(".suno.ai");
    }

    private void validatePagination(long page, long size) {
        if (page < 1 || size < 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "分页参数必须大于零");
        }
    }

    private MusicLibrary owned(Long uid, Long id) {
        MusicLibrary m = library.selectById(id);
        if (m == null || !m.getUserId().equals(uid) || Integer.valueOf(1).equals(m.getDeleted())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "作品不存在");
        }
        return m;
    }

    public static TrackView view(MusicLibrary m) {
        return new TrackView(m.getId(), m.getTaskId(), m.getProviderSongId(), m.getTitle(), m.getStatus(),
                m.getAudioUrl(), m.getCoverUrl(), m.getLyrics(), m.getStyleTags(), m.getDuration(),
                m.getModelVersion(), m.getSourceType(), Integer.valueOf(1).equals(m.getFavorite()), m.getCreatedAt());
    }
}
