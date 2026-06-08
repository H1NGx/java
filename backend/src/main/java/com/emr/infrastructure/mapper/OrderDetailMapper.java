package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.OrderDetail;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 处方明细（订单明细） Mapper 接口
 *
 * 负责处方明细（order_detail）表的数据访问操作，记录每个处方单中包含的具体药品信息。
 * 每个处方订单可包含多种药品，每种药品在 order_detail 表中对应一条记录。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：OrderDetail
 * 主要关联表：medication_orders（处方订单）、medications（药品）、medical_records（病历）
 */
@Mapper
public interface OrderDetailMapper extends BaseMapper<OrderDetail> {

    /**
     * 根据处方订单ID查询该订单下所有药品明细
     *
     * 关联查询药品名称、价格、规格信息，用于处方详情页面展示药品列表。
     *
     * 对应的 SQL：SELECT od.*, m.name AS medication_name, m.price, m.specification FROM order_detail od LEFT JOIN medications m ON od.medication_id = m.medication_id WHERE od.order_id = #{orderId}
     *
     * @param orderId 处方订单唯一标识ID
     * @return 该订单下的所有药品明细列表
     */
    @Select("SELECT od.*, m.name AS medication_name, m.price, m.specification " +
            "FROM order_detail od " +
            "LEFT JOIN medications m ON od.medication_id = m.medication_id " +
            "WHERE od.order_id = #{orderId}")
    List<OrderDetail> getDetailByOrderId(@Param("orderId") Long orderId);

    /**
     * 根据病历记录ID查询该病历涉及的所有药品名称（去重排序）
     *
     * 通过多条路径关联处方订单：
     * 1. 处方直接关联该病历的 record_id
     * 2. 处方关联的预约与病历的预约相同
     * 3. 处方与病历在同一天、同一患者
     * 使用 DISTINCT 去重，按药品名称升序排列。用于病历详情页面展示用药列表。
     *
     * 对应的 SQL：SELECT DISTINCT m.name FROM medical_records mr JOIN medication_orders mo ON (...) JOIN order_detail od ON od.order_id = mo.order_id JOIN medications m ON od.medication_id = m.medication_id WHERE mr.record_id = #{recordId} ORDER BY m.name
     *
     * @param recordId 病历记录唯一标识ID
     * @return 去重后的药品名称列表
     */
    @Select("SELECT DISTINCT m.name " +
            "FROM medical_records mr " +
            "JOIN medication_orders mo ON " +
            "  (mo.medical_record_id = mr.record_id " +
            "   OR (mr.appointment_id IS NOT NULL AND mo.appointment_id = mr.appointment_id) " +
            "   OR (mo.patient_id = mr.patient_id AND DATE(mo.order_date) = DATE(mr.record_date))) " +
            "JOIN order_detail od ON od.order_id = mo.order_id " +
            "JOIN medications m ON od.medication_id = m.medication_id " +
            "WHERE mr.record_id = #{recordId} " +
            "ORDER BY m.name")
    List<String> getMedicationNamesByMedicalRecordId(@Param("recordId") Long recordId);

    /**
     * 删除指定处方订单下的所有药品明细（物理删除）
     *
     * 对应的 SQL：DELETE FROM order_detail WHERE order_id = #{orderId}
     *
     * @param orderId 处方订单唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM order_detail WHERE order_id = #{orderId}")
    int deleteByOrderId(@Param("orderId") Long orderId);

    /**
     * 删除指定患者的所有处方药品明细（物理删除，通过关联 medication_orders 表）
     *
     * 通过 INNER JOIN 关联处方订单表，仅删除属于该患者处方的明细。
     * 用于患者账户注销时的级联数据清理。
     *
     * 对应的 SQL：DELETE od FROM order_detail od INNER JOIN medication_orders mo ON od.order_id = mo.order_id WHERE mo.patient_id = #{patientId}
     *
     * @param patientId 患者唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE od FROM order_detail od " +
            "INNER JOIN medication_orders mo ON od.order_id = mo.order_id " +
            "WHERE mo.patient_id = #{patientId}")
    int deleteByPatientId(@Param("patientId") Long patientId);

    /**
     * 删除指定医生的所有处方药品明细（物理删除，通过关联 medication_orders 表）
     *
     * 通过 INNER JOIN 关联处方订单表，仅删除属于该医生处方的明细。
     * 用于医生账户注销时的级联数据清理。
     *
     * 对应的 SQL：DELETE od FROM order_detail od INNER JOIN medication_orders mo ON od.order_id = mo.order_id WHERE mo.doctor_id = #{doctorId}
     *
     * @param doctorId 医生唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE od FROM order_detail od " +
            "INNER JOIN medication_orders mo ON od.order_id = mo.order_id " +
            "WHERE mo.doctor_id = #{doctorId}")
    int deleteByDoctorId(@Param("doctorId") Long doctorId);
}
