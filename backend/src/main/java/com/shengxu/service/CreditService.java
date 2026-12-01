package com.shengxu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shengxu.dto.MusicDtos.CreditRecordView;
import com.shengxu.dto.MusicDtos.CreditView;
import com.shengxu.dto.MusicDtos.PageView;
import com.shengxu.entity.CreditRecord;
import com.shengxu.entity.UserCredit;
import com.shengxu.mapper.CreditRecordMapper;
import com.shengxu.mapper.UserCreditMapper;
import com.shengxu.utils.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CreditService {
    private final UserCreditMapper credits;
    private final CreditRecordMapper records;

    public CreditService(UserCreditMapper credits, CreditRecordMapper records) {
        this.credits = credits;
        this.records = records;
    }

    public CreditView balance(Long uid) {
        UserCredit c = credits.selectOne(new LambdaQueryWrapper<UserCredit>().eq(UserCredit::getUserId, uid));
        return new CreditView(c == null ? 0 : c.getBalance());
    }

    public PageView<CreditRecordView> records(Long uid, long page, long size) {
        if (page < 1 || size < 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "分页参数必须大于零");
        }
        var p = records.selectPage(
                new Page<>(page, Math.min(size, 50)),
                new LambdaQueryWrapper<CreditRecord>()
                        .eq(CreditRecord::getUserId, uid)
                        .orderByDesc(CreditRecord::getCreatedAt));
        return new PageView<>(
                p.getRecords().stream()
                        .map(r -> new CreditRecordView(
                                r.getId(), r.getRecordType(), r.getAmount(),
                                r.getBalanceAfter(), r.getRemark(), r.getCreatedAt()))
                        .toList(),
                p.getTotal(), p.getCurrent(), p.getSize());
    }
}
