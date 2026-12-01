package com.shengxu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shengxu.entity.MusicShare;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface MusicShareMapper extends BaseMapper<MusicShare> {
    @Update("UPDATE music_share SET access_count = COALESCE(access_count, 0) + 1, last_accessed_at = NOW(3) WHERE id = #{id}")
    int incrementAccess(@Param("id") Long id);
}
