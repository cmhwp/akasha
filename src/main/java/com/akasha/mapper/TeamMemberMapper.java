package com.akasha.mapper;

import com.akasha.entity.TeamMember;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface TeamMemberMapper extends BaseMapper<TeamMember> {

    @Select("SELECT tm.*, t.name as team_name FROM team_member tm " +
            "LEFT JOIN team t ON tm.team_id = t.id " +
            "WHERE tm.user_id = #{userId} AND t.deleted = 0")
    List<TeamMember> selectByUserId(@Param("userId") Long userId);
}
