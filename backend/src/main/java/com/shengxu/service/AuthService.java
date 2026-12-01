package com.shengxu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.shengxu.dto.AuthDtos.Login;
import com.shengxu.dto.AuthDtos.Register;
import com.shengxu.dto.AuthDtos.UserView;
import com.shengxu.entity.CreditRecord;
import com.shengxu.entity.User;
import com.shengxu.entity.UserCredit;
import com.shengxu.mapper.CreditRecordMapper;
import com.shengxu.mapper.UserCreditMapper;
import com.shengxu.mapper.UserMapper;
import com.shengxu.utils.BusinessException;
import com.shengxu.utils.JwtUtils;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;

@Service
public class AuthService {
    private final UserMapper users;
    private final UserCreditMapper credits;
    private final CreditRecordMapper records;
    private final PasswordEncoder encoder;
    private final JwtUtils jwt;
    private final StringRedisTemplate redis;
    private final TransactionTemplate tx;
    private final boolean secure;

    public AuthService(UserMapper users,
                       UserCreditMapper credits,
                       CreditRecordMapper records,
                       PasswordEncoder encoder,
                       JwtUtils jwt,
                       StringRedisTemplate redis,
                       TransactionTemplate tx,
                       @Value("${app.jwt.cookie-secure}") boolean secure) {
        this.users = users;
        this.credits = credits;
        this.records = records;
        this.encoder = encoder;
        this.jwt = jwt;
        this.redis = redis;
        this.tx = tx;
        this.secure = secure;
    }

    public UserView register(Register in, HttpServletResponse response) {
        String normalizedEmail = in.email().trim().toLowerCase();
        String normalizedUsername = in.username().trim();
        User created;
        try {
            created = tx.execute(status -> {
                if (users.selectCount(new LambdaQueryWrapper<User>().eq(User::getEmail, normalizedEmail)) > 0) {
                    throw new BusinessException(HttpStatus.CONFLICT, "该邮箱已注册");
                }
                if (users.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, normalizedUsername)) > 0) {
                    throw new BusinessException(HttpStatus.CONFLICT, "用户名已存在");
                }
                User u = new User();
                u.setId(IdWorker.getId());
                u.setUsername(normalizedUsername);
                u.setEmail(normalizedEmail);
                u.setPasswordHash(encoder.encode(in.password()));
                u.setRole("USER");
                users.insert(u);

                UserCredit credit = new UserCredit();
                credit.setId(IdWorker.getId());
                credit.setUserId(u.getId());
                credit.setBalance(100);
                credit.setVersion(0);
                credits.insert(credit);

                CreditRecord record = new CreditRecord();
                record.setId(IdWorker.getId());
                record.setUserId(u.getId());
                record.setRecordType("GRANT");
                record.setAmount(100);
                record.setBalanceAfter(100);
                record.setBusinessNo("REGISTER:" + u.getId());
                record.setRemark("新用户注册赠送");
                records.insert(record);
                return u;
            });
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(HttpStatus.CONFLICT, "用户名或邮箱已存在");
        }
        if (created == null) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "注册失败");
        }
        issue(created, response);
        return new UserView(created.getId(), created.getUsername(), created.getEmail(), null, 100, created.getRole());
    }

    public UserView login(Login in, HttpServletResponse response) {
        User u = users.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, in.email().trim().toLowerCase()));
        if (u == null || !encoder.matches(in.password(), u.getPasswordHash())) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "邮箱或密码错误");
        }
        issue(u, response);
        return view(u);
    }

    public void logout(HttpServletRequest req, HttpServletResponse res) {
        if (req.getCookies() != null) {
            for (Cookie c : req.getCookies()) {
                if ("SHENGXU_TOKEN".equals(c.getName())) {
                    try {
                        redis.delete("session:" + jwt.parse(c.getValue()).getId());
                    } catch (Exception ignored) {
                    }
                    break;
                }
            }
        }
        ResponseCookie cookie = ResponseCookie.from("SHENGXU_TOKEN", "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
        res.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public UserView me(Long id) {
        User u = users.selectById(id);
        if (u == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "登录状态已失效");
        }
        return view(u);
    }

    private UserView view(User u) {
        UserCredit c = credits.selectOne(new LambdaQueryWrapper<UserCredit>().eq(UserCredit::getUserId, u.getId()));
        String role = (u.getRole() == null || u.getRole().isBlank()) ? "USER" : u.getRole();
        return new UserView(u.getId(), u.getUsername(), u.getEmail(), u.getAvatarUrl(), c == null ? 0 : c.getBalance(), role);
    }

    private void issue(User user, HttpServletResponse res) {
        JwtUtils.Token t = jwt.create(user.getId(), user.getRole());
        redis.opsForValue().set("session:" + t.jti(), user.getId().toString(), Duration.ofSeconds(t.ttl()));
        ResponseCookie cookie = ResponseCookie.from("SHENGXU_TOKEN", t.value())
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(t.ttl())
                .build();
        res.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
