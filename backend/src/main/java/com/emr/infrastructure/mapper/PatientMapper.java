package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Patient;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 患者信息 Mapper 接口
 *
 * 负责患者（patients）表的数据访问操作，包括按患者ID查询患者信息、
 * 按身份证号统计患者数量等。继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：Patient
 * 主要关联表：p_account（患者账号）、appointments（预约）、medical_records（病历）
 */
@Mapper
public interface PatientMapper extends BaseMapper<Patient> {

    /**
     * 根据患者ID查询患者基本信息
     *
     * 对应的 SQL：SELECT * FROM patients WHERE patient_id = #{patientId}
     *
     * @param patientId 患者唯一标识ID
     * @return 患者实体，如果未找到则返回 null
     */
    @Select("SELECT * FROM patients WHERE patient_id = #{patientId}")
    Patient getByPatientId(@Param("patientId") Long patientId);

    /**
     * 根据身份证号统计患者数量（用于判断身份证号是否已被注册）
     *
     * 对应的 SQL：SELECT COUNT(1) FROM patients WHERE id_card = #{idCard}
     *
     * @param idCard 身份证号码
     * @return 匹配的患者数量，0表示未注册，大于0表示已存在
     */
    @Select("SELECT COUNT(1) FROM patients WHERE id_card = #{idCard}")
    int countByIdCard(@Param("idCard") String idCard);
}
