package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.MedicationOrder;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface MedicationOrderMapper extends BaseMapper<MedicationOrder> {

    @Select("SELECT mo.*, p.name AS patient_name, d.name AS doctor_name, " +
            "dept.name AS department_name, ph.name AS pharmacy_name, n.name AS pickup_nurse_name " +
            "FROM medication_orders mo " +
            "LEFT JOIN patients p ON mo.patient_id = p.patient_id " +
            "LEFT JOIN doctors d ON mo.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON mo.department_id = dept.department_id " +
            "LEFT JOIN pharmacies ph ON mo.pharmacy_id = ph.pharmacy_id " +
            "LEFT JOIN nurses n ON mo.pickup_nurse_id = n.nurse_id " +
            "WHERE mo.patient_id = #{patientId} ORDER BY mo.order_date DESC")
    List<MedicationOrder> getOrderByPatientId(@Param("patientId") Long patientId);

    @Select("SELECT mo.*, p.name AS patient_name, d.name AS doctor_name, " +
            "dept.name AS department_name, ph.name AS pharmacy_name " +
            "FROM medication_orders mo " +
            "LEFT JOIN patients p ON mo.patient_id = p.patient_id " +
            "LEFT JOIN doctors d ON mo.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON mo.department_id = dept.department_id " +
            "LEFT JOIN pharmacies ph ON mo.pharmacy_id = ph.pharmacy_id " +
            "WHERE p.name LIKE CONCAT('%', #{patientName}, '%') ORDER BY mo.order_date DESC")
    List<MedicationOrder> getOrderByPatientName(@Param("patientName") String patientName);

    @Select("SELECT mo.*, p.name AS patient_name, d.name AS doctor_name, " +
            "dept.name AS department_name, ph.name AS pharmacy_name, n.name AS pickup_nurse_name " +
            "FROM medication_orders mo " +
            "LEFT JOIN patients p ON mo.patient_id = p.patient_id " +
            "LEFT JOIN doctors d ON mo.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON mo.department_id = dept.department_id " +
            "LEFT JOIN pharmacies ph ON mo.pharmacy_id = ph.pharmacy_id " +
            "LEFT JOIN nurses n ON mo.pickup_nurse_id = n.nurse_id " +
            "WHERE mo.doctor_id = #{doctorId} ORDER BY mo.order_date DESC")
    List<MedicationOrder> getOrderByDoctorId(@Param("doctorId") Long doctorId);

    @Select("SELECT mo.*, p.name AS patient_name, d.name AS doctor_name, " +
            "dept.name AS department_name, ph.name AS pharmacy_name, n.name AS pickup_nurse_name " +
            "FROM medication_orders mo " +
            "LEFT JOIN patients p ON mo.patient_id = p.patient_id " +
            "LEFT JOIN doctors d ON mo.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON mo.department_id = dept.department_id " +
            "LEFT JOIN pharmacies ph ON mo.pharmacy_id = ph.pharmacy_id " +
            "LEFT JOIN nurses n ON mo.pickup_nurse_id = n.nurse_id " +
            "WHERE mo.doctor_id = #{doctorId} AND p.name LIKE CONCAT('%', #{patientName}, '%') " +
            "ORDER BY mo.order_date DESC")
    List<MedicationOrder> getOrderByDoctorIdAndName(@Param("doctorId") Long doctorId,
                                                      @Param("patientName") String patientName);

    @Select("SELECT mo.*, p.name AS patient_name, d.name AS doctor_name, " +
            "dept.name AS department_name, ph.name AS pharmacy_name, ph.location AS pharmacy_location, " +
            "n.name AS pickup_nurse_name " +
            "FROM medication_orders mo " +
            "LEFT JOIN patients p ON mo.patient_id = p.patient_id " +
            "LEFT JOIN doctors d ON mo.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON mo.department_id = dept.department_id " +
            "LEFT JOIN pharmacies ph ON mo.pharmacy_id = ph.pharmacy_id " +
            "LEFT JOIN nurses n ON mo.pickup_nurse_id = n.nurse_id " +
            "WHERE mo.order_id = #{orderId}")
    MedicationOrder getOrderDetailById(@Param("orderId") Long orderId);

    @Select("SELECT mo.*, p.name AS patient_name, d.name AS doctor_name, " +
            "dept.name AS department_name, ph.name AS pharmacy_name, ph.location AS pharmacy_location, " +
            "n.name AS pickup_nurse_name " +
            "FROM medication_orders mo " +
            "LEFT JOIN patients p ON mo.patient_id = p.patient_id " +
            "LEFT JOIN doctors d ON mo.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON mo.department_id = dept.department_id " +
            "LEFT JOIN pharmacies ph ON mo.pharmacy_id = ph.pharmacy_id " +
            "LEFT JOIN nurses n ON mo.pickup_nurse_id = n.nurse_id " +
            "WHERE mo.medical_record_id = #{recordId} ORDER BY mo.order_date DESC")
    List<MedicationOrder> getOrdersByMedicalRecordId(@Param("recordId") Long recordId);

    @Select("SELECT mo.*, p.name AS patient_name, d.name AS doctor_name, " +
            "dept.name AS department_name, ph.name AS pharmacy_name, n.name AS pickup_nurse_name " +
            "FROM medication_orders mo " +
            "JOIN doctor_nurse_relations r ON r.doctor_id = mo.doctor_id AND r.nurse_id = #{nurseId} " +
            "LEFT JOIN patients p ON mo.patient_id = p.patient_id " +
            "LEFT JOIN doctors d ON mo.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON mo.department_id = dept.department_id " +
            "LEFT JOIN pharmacies ph ON mo.pharmacy_id = ph.pharmacy_id " +
            "LEFT JOIN nurses n ON mo.pickup_nurse_id = n.nurse_id " +
            "ORDER BY CASE WHEN mo.pickup_status IN ('未取药', '待取药') THEN 0 ELSE 1 END, mo.order_date DESC")
    List<MedicationOrder> getOrderByNurseId(@Param("nurseId") Long nurseId);

    @Select("SELECT mo.*, p.name AS patient_name, d.name AS doctor_name, " +
            "dept.name AS department_name, ph.name AS pharmacy_name, n.name AS pickup_nurse_name " +
            "FROM medication_orders mo " +
            "JOIN doctor_nurse_relations r ON r.doctor_id = mo.doctor_id AND r.nurse_id = #{nurseId} " +
            "LEFT JOIN patients p ON mo.patient_id = p.patient_id " +
            "LEFT JOIN doctors d ON mo.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON mo.department_id = dept.department_id " +
            "LEFT JOIN pharmacies ph ON mo.pharmacy_id = ph.pharmacy_id " +
            "LEFT JOIN nurses n ON mo.pickup_nurse_id = n.nurse_id " +
            "WHERE p.name LIKE CONCAT('%', #{patientName}, '%') " +
            "ORDER BY CASE WHEN mo.pickup_status IN ('未取药', '待取药') THEN 0 ELSE 1 END, mo.order_date DESC")
    List<MedicationOrder> getOrderByNurseIdAndName(@Param("nurseId") Long nurseId,
                                                    @Param("patientName") String patientName);

    @Select("SELECT COUNT(1) FROM medication_orders mo " +
            "JOIN doctor_nurse_relations r ON r.doctor_id = mo.doctor_id " +
            "WHERE mo.order_id = #{orderId} AND r.nurse_id = #{nurseId}")
    int countOrderAssignedToNurse(@Param("orderId") Long orderId, @Param("nurseId") Long nurseId);

    @Select("SELECT COUNT(1) FROM medication_orders " +
            "WHERE patient_id = #{patientId} " +
            "AND status = '待取药' AND pickup_status IN ('未取药', '待取药')")
    int countPendingPickupByPatientId(@Param("patientId") Long patientId);

    @Select("SELECT COALESCE(SUM(od.subtotal), 0) " +
            "FROM medication_orders mo " +
            "JOIN order_detail od ON od.order_id = mo.order_id " +
            "WHERE mo.patient_id = #{patientId} " +
            "AND mo.order_date BETWEEN #{startAt} AND #{endAt}")
    BigDecimal sumMedicationCostByPatientBetween(@Param("patientId") Long patientId,
                                                 @Param("startAt") LocalDateTime startAt,
                                                 @Param("endAt") LocalDateTime endAt);

    @Update("UPDATE medication_orders SET status = #{status} WHERE order_id = #{orderId}")
    void updateStatus(@Param("orderId") Long orderId, @Param("status") String status);

    @Update("UPDATE medication_orders SET status = #{status}, pickup_status = #{pickupStatus} " +
            "WHERE order_id = #{orderId}")
    int updateOrderAndPickupStatus(@Param("orderId") Long orderId,
                                   @Param("status") String status,
                                   @Param("pickupStatus") String pickupStatus);

    @Update("UPDATE medication_orders SET status = #{status}, pickup_status = #{pickupStatus}, " +
            "pickup_nurse_id = #{nurseId}, pickup_time = #{pickupTime} WHERE order_id = #{orderId}")
    int updatePickupByNurse(@Param("orderId") Long orderId,
                            @Param("status") String status,
                            @Param("pickupStatus") String pickupStatus,
                            @Param("nurseId") Long nurseId,
                            @Param("pickupTime") LocalDateTime pickupTime);

    @Update("UPDATE medication_orders SET appointment_id = NULL WHERE appointment_id = #{appointmentId}")
    int clearAppointmentId(@Param("appointmentId") Long appointmentId);

    @Delete("DELETE FROM medication_orders WHERE patient_id = #{patientId}")
    int deleteByPatientId(@Param("patientId") Long patientId);

    @Delete("DELETE FROM medication_orders WHERE doctor_id = #{doctorId}")
    int deleteByDoctorId(@Param("doctorId") Long doctorId);
}
