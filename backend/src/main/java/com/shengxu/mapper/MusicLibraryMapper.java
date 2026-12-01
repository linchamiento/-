package com.shengxu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shengxu.entity.MusicLibrary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MusicLibraryMapper extends BaseMapper<MusicLibrary> {
    @Select("SELECT * FROM music_library WHERE provider_song_id = #{providerSongId} LIMIT 1")
    MusicLibrary findAnyByProviderSongId(@Param("providerSongId") String providerSongId);
}
