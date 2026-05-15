package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Ward;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface WardMapper extends BaseMapper<Ward> {

    @Select("SELECT * FROM wards WHERE available_beds > 0")
    List<Ward> getAvailableWards();

    @Update("UPDATE wards SET available_beds = available_beds - 1 WHERE ward_id = #{wardId} AND available_beds > 0")
    int occupyBed(@Param("wardId") Long wardId);

    @Update("UPDATE wards SET available_beds = available_beds + 1 WHERE ward_id = #{wardId}")
    int releaseBed(@Param("wardId") Long wardId);
}
