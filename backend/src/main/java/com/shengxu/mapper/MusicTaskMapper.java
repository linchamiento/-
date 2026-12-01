package com.shengxu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shengxu.entity.MusicTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface MusicTaskMapper extends BaseMapper<MusicTask> {
    @Update("UPDATE music_task SET submit_stage='SUBMITTING', status='PROCESSING' WHERE id=#{id} AND submit_stage='CREATED'")
    int claimSubmit(Long id);

    @Update("UPDATE music_task SET submit_stage='UNCERTAIN', status='UNCERTAIN', error_message='提交超时，状态待确认', updated_at=NOW(3) " +
            "WHERE submit_stage='SUBMITTING' AND updated_at < NOW() - INTERVAL 5 MINUTE")
    int recoverStaleSubmitting();
}
