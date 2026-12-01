package com.shengxu.service;

import com.shengxu.entity.User;
import com.shengxu.mapper.UserMapper;
import com.shengxu.utils.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class UserService {
    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private static final int MAX_DIMENSION = 4096;
    private final UserMapper users;
    private final Path root;

    public UserService(UserMapper users, @Value("${app.uploads}") String root) {
        this.users = users;
        this.root = Paths.get(root).toAbsolutePath().normalize();
    }

    public User update(Long id, String username) {
        if (username == null || username.trim().length() < 2 || username.trim().length() > 40) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "用户名长度应为 2–40 个字符");
        }
        User u = users.selectById(id);
        if (u == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        u.setUsername(username.trim());
        try {
            users.updateById(u);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在");
        }
        return u;
    }

    public String avatar(Long id, MultipartFile f) {
        if (f == null || f.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "请选择 JPG、PNG 或 WebP 图片");
        }
        String type = f.getContentType();
        if (type == null || !(type.equals("image/jpeg") || type.equals("image/png") || type.equals("image/webp"))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "请选择 JPG、PNG 或 WebP 图片");
        }
        User u = users.selectById(id);
        if (u == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        }

        byte[] rawBytes;
        try {
            rawBytes = f.getBytes();
        } catch (Exception e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "无法读取上传的图片文件");
        }

        String oldAvatarUrl = u.getAvatarUrl();
        try {
            Files.createDirectories(root);
            String name;
            if ("image/webp".equals(type)) {
                if (!isValidWebp(rawBytes)) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "无效的 WebP 图片文件");
                }
                name = id + "-" + UUID.randomUUID() + ".webp";
                Path target = resolveSafeTarget(name);
                Files.write(target, rawBytes);
            } else {
                BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(rawBytes));
                if (decoded == null || decoded.getWidth() <= 0 || decoded.getHeight() <= 0
                        || decoded.getWidth() > MAX_DIMENSION || decoded.getHeight() > MAX_DIMENSION) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "图片内容无效或尺寸超过 4096px 限制");
                }
                String format = "image/png".equals(type) ? "png" : "jpg";
                name = id + "-" + UUID.randomUUID() + "." + format;
                Path target = resolveSafeTarget(name);
                BufferedImage outputImage = "jpg".equals(format) ? stripAlpha(decoded) : decoded;
                if (!ImageIO.write(outputImage, format, target.toFile())) {
                    throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "头像保存失败");
                }
            }
            u.setAvatarUrl("/uploads/" + name);
            users.updateById(u);
            deleteOldAvatar(oldAvatarUrl);
            return u.getAvatarUrl();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Avatar save failed userId={}", id, e);
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "头像保存失败");
        }
    }

    private Path resolveSafeTarget(String name) {
        Path target = root.resolve(name).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "非法的保存路径");
        }
        return target;
    }

    private boolean isValidWebp(byte[] bytes) {
        if (bytes == null || bytes.length < 12) {
            return false;
        }
        String riff = new String(bytes, 0, 4, StandardCharsets.US_ASCII);
        String webp = new String(bytes, 8, 4, StandardCharsets.US_ASCII);
        return "RIFF".equals(riff) && "WEBP".equals(webp);
    }

    private BufferedImage stripAlpha(BufferedImage src) {
        if (!src.getColorModel().hasAlpha()) {
            return src;
        }
        BufferedImage rgb = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = rgb.createGraphics();
        g.drawImage(src, 0, 0, java.awt.Color.WHITE, null);
        g.dispose();
        return rgb;
    }

    private void deleteOldAvatar(String oldAvatarUrl) {
        if (oldAvatarUrl == null || !oldAvatarUrl.startsWith("/uploads/")) {
            return;
        }
        String fileName = oldAvatarUrl.substring("/uploads/".length());
        if (fileName.isBlank() || fileName.contains("/") || fileName.contains("\\") || fileName.contains("..")) {
            return;
        }
        try {
            Path oldPath = root.resolve(fileName).normalize();
            if (oldPath.startsWith(root)) {
                Files.deleteIfExists(oldPath);
            }
        } catch (Exception e) {
            log.warn("Failed to remove previous avatar path={}", oldAvatarUrl, e);
        }
    }
}
