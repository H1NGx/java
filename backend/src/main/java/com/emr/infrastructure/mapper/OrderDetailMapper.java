package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.OrderDetail;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OrderDetailMapper extends BaseMapper<OrderDetail> {

    @Select("SELECT od.*, m.name AS medication_name, m.price, m.specification " +
            "FROM order_detail od " +
            "LEFT JOIN medications m ON od.medication_id = m.medication_id " +
            "WHERE od.order_id = #{orderId}")
    List<OrderDetail> getDetailByOrderId(@Param("orderId") Long orderId);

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

    @Delete("DELETE FROM order_detail WHERE order_id = #{orderId}")
    int deleteByOrderId(@Param("orderId") Long orderId);

    @Delete("DELETE od FROM order_detail od " +
            "INNER JOIN medication_orders mo ON od.order_id = mo.order_id " +
            "WHERE mo.patient_id = #{patientId}")
    int deleteByPatientId(@Param("patientId") Long patientId);

    @Delete("DELETE od FROM order_detail od " +
            "INNER JOIN medication_orders mo ON od.order_id = mo.order_id " +
            "WHERE mo.doctor_id = #{doctorId}")
    int deleteByDoctorId(@Param("doctorId") Long doctorId);
}
