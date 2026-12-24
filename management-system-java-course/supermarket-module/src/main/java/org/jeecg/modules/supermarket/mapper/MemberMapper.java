package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.supermarket.entity.Member;
@Mapper
public interface MemberMapper extends BaseMapper<Member> {
 @Select("select * from sm_member where id=#{id} and del_flag=0 for update") Member selectForUpdate(@Param("id") String id);
 @Select("select coalesce(max(member_no), 'HY0000') from sm_member where member_no like 'HY%'") String maxMemberNo();
}
