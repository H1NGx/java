package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Ward;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 病房信息 Mapper 接口
 *
 * 负责病房（wards）表的数据访问操作，主要管理病房的床位资源。
 * 核心操作包括查询可用病房、占用床位和释放床位。
 * 所有床位操作均带有数量校验，确保不会出现负库存（可用床位小于0）。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：Ward
 * 主要关联表：admission_records（住院记录）
 */
@Mapper
public interface WardMapper extends BaseMapper<Ward> {

    /**
     * 查询所有有可用床位的病房列表
     *
     * 仅返回 available_beds > 0 的病房，用于入院时的病房选择界面。
     *
     * 对应的 SQL：SELECT * FROM wards WHERE available_beds > 0
     *
     * @return 有可用床位的病房列表
     */
    @Select("SELECT * FROM wards WHERE available_beds > 0")
    List<Ward> getAvailableWards();

    /**
     * 占用指定病房的一个床位（床位减1操作）
     *
     * 带有安全校验：仅当 available_beds > 0 时才执行更新，防止并发场景下的超卖。
     * 如果病房没有可用床位，更新不会生效（返回0）。
     *
     * 对应的 SQL：UPDATE wards SET available_beds = available_beds - 1 WHERE ward_id = #{wardId} AND available_beds > 0
     *
     * @param wardId 病房唯一标识ID
     * @return 被更新的记录数量（1表示成功占用，0表示无可用床位）
     */
    @Update("UPDATE wards SET available_beds = available_beds - 1 WHERE ward_id = #{wardId} AND available_beds > 0")
    int occupyBed(@Param("wardId") Long wardId);

    /**
     * 释放指定病房的一个床位（床位加1操作）
     *
     * 在患者出院或取消住院时调用，恢复病房的可用床位数。
     *
     * 对应的 SQL：UPDATE wards SET available_beds = available_beds + 1 WHERE ward_id = #{wardId}
     *
     * @param wardId 病房唯一标识ID
     * @return 被更新的记录数量
     */
    @Update("UPDATE wards SET available_beds = available_beds + 1 WHERE ward_id = #{wardId}")
    int releaseBed(@Param("wardId") Long wardId);
}
