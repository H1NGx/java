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

/**
 * 药品处方/用药订单 Mapper 接口
 *
 * 负责药品处方（medication_orders）表的数据访问操作，是药房、医生、护士三方协作的核心 Mapper。
 * 支持按患者、医生、护士、病历等多种维度查询处方订单，以及处方状态更新、取药操作。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：MedicationOrder
 * 主要关联表：patients（患者）、doctors（医生）、department（科室）、
 *            pharmacies（药房）、nurses（护士）、doctor_nurse_relations（医护关系）、
 *            order_detail（处方明细）、medical_records（病历）
 */
@Mapper
public interface MedicationOrderMapper extends BaseMapper<MedicationOrder> {

    /**
     * 根据患者ID查询该患者的所有处方订单（按开单日期降序）
     *
     * 关联查询患者姓名、医生姓名、科室名称、药房名称、取药护士姓名，
     * 用于患者端"我的处方"列表展示。
     *
     * 对应的 SQL：SELECT mo.*, p.name, d.name, dept.name, ph.name, n.name FROM medication_orders mo LEFT JOIN patients p... LEFT JOIN doctors d... LEFT JOIN department dept... LEFT JOIN pharmacies ph... LEFT JOIN nurses n... WHERE mo.patient_id = #{patientId} ORDER BY mo.order_date DESC
     *
     * @param patientId 患者唯一标识ID
     * @return 该患者的所有处方订单列表，按开单日期降序排列
     */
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

    /**
     * 根据患者姓名模糊查询处方订单（按开单日期降序）
     *
     * 适用于药房管理员或系统管理员按患者姓名搜索处方的场景。
     *
     * 对应的 SQL：SELECT mo.*, p.name, d.name, dept.name, ph.name FROM medication_orders mo LEFT JOIN patients p... LEFT JOIN doctors d... LEFT JOIN department dept... LEFT JOIN pharmacies ph... WHERE p.name LIKE CONCAT('%', #{patientName}, '%') ORDER BY mo.order_date DESC
     *
     * @param patientName 患者姓名（支持模糊匹配）
     * @return 匹配患者姓名的处方订单列表，按开单日期降序排列
     */
    @Select("SELECT mo.*, p.name AS patient_name, d.name AS doctor_name, " +
            "dept.name AS department_name, ph.name AS pharmacy_name " +
            "FROM medication_orders mo " +
            "LEFT JOIN patients p ON mo.patient_id = p.patient_id " +
            "LEFT JOIN doctors d ON mo.doctor_id = d.doctor_id " +
            "LEFT JOIN department dept ON mo.department_id = dept.department_id " +
            "LEFT JOIN pharmacies ph ON mo.pharmacy_id = ph.pharmacy_id " +
            "WHERE p.name LIKE CONCAT('%', #{patientName}, '%') ORDER BY mo.order_date DESC")
    List<MedicationOrder> getOrderByPatientName(@Param("patientName") String patientName);

    /**
     * 根据医生ID查询该医生开具的所有处方订单（按开单日期降序）
     *
     * 关联查询患者、药房、取药护士等信息，用于医生端"我的处方"列表。
     *
     * 对应的 SQL：SELECT mo.*, p.name, d.name, dept.name, ph.name, n.name FROM medication_orders mo LEFT JOIN ... WHERE mo.doctor_id = #{doctorId} ORDER BY mo.order_date DESC
     *
     * @param doctorId 医生唯一标识ID
     * @return 该医生开具的所有处方订单列表，按开单日期降序排列
     */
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

    /**
     * 根据医生ID和患者姓名模糊查询处方订单（按开单日期降序）
     *
     * 结合医生身份和患者姓名进行处方搜索，用于医生端搜索特定患者的处方。
     *
     * 对应的 SQL：SELECT mo.*, p.name, d.name, dept.name, ph.name, n.name FROM medication_orders mo LEFT JOIN ... WHERE mo.doctor_id = #{doctorId} AND p.name LIKE CONCAT('%', #{patientName}, '%') ORDER BY mo.order_date DESC
     *
     * @param doctorId    医生唯一标识ID
     * @param patientName 患者姓名（支持模糊匹配）
     * @return 符合条件的处方订单列表，按开单日期降序排列
     */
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

    /**
     * 根据处方订单ID查询处方完整详情
     *
     * 返回最完整的处方信息，包括药房位置等，用于处方详情页面。
     *
     * 对应的 SQL：SELECT mo.*, p.name, d.name, dept.name, ph.name, ph.location, n.name FROM medication_orders mo LEFT JOIN ... WHERE mo.order_id = #{orderId}
     *
     * @param orderId 处方订单唯一标识ID
     * @return 处方完整详情实体，如果未找到则返回 null
     */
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

    /**
     * 根据病历ID查询关联的所有处方订单（按开单日期降序）
     *
     * 用于病历详情页面展示该次就诊的全部处方。
     *
     * 对应的 SQL：SELECT mo.*, p.name, d.name, dept.name, ph.name, ph.location, n.name FROM medication_orders mo LEFT JOIN ... WHERE mo.medical_record_id = #{recordId} ORDER BY mo.order_date DESC
     *
     * @param recordId 病历记录唯一标识ID
     * @return 该病历关联的所有处方订单列表，按开单日期降序排列
     */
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

    /**
     * 根据护士ID查询该护士可处理的所有处方订单
     *
     * 通过 doctor_nurse_relations 关系表过滤，只返回与该护士所属医生关联的处方。
     * 排序规则：未取药/待取药的处方优先排在前面，然后是其他状态的处方，按开单日期降序排列。
     * 用于护士端"取药管理"列表。
     *
     * 对应的 SQL：SELECT mo.*, p.name, d.name, dept.name, ph.name, n.name FROM medication_orders mo JOIN doctor_nurse_relations r ON r.doctor_id = mo.doctor_id AND r.nurse_id = #{nurseId} LEFT JOIN ... ORDER BY CASE WHEN mo.pickup_status IN ('未取药', '待取药') THEN 0 ELSE 1 END, mo.order_date DESC
     *
     * @param nurseId 护士唯一标识ID
     * @return 该护士可处理的处方订单列表
     */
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

    /**
     * 根据护士ID和患者姓名模糊查询处方订单
     *
     * 结合护士权限和患者姓名搜索处方，排序规则同 getOrderByNurseId。
     *
     * 对应的 SQL：SELECT mo.*, p.name, d.name, dept.name, ph.name, n.name FROM medication_orders mo JOIN doctor_nurse_relations r ON r.doctor_id = mo.doctor_id AND r.nurse_id = #{nurseId} LEFT JOIN ... WHERE p.name LIKE CONCAT('%', #{patientName}, '%') ORDER BY CASE WHEN mo.pickup_status IN ('未取药', '待取药') THEN 0 ELSE 1 END, mo.order_date DESC
     *
     * @param nurseId     护士唯一标识ID
     * @param patientName 患者姓名（支持模糊匹配）
     * @return 符合条件的处方订单列表
     */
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

    /**
     * 统计指定处方是否属于该护士的管辖范围（通过医护关系判断）
     *
     * 用于权限验证，确保护士只能处理其关联医生的处方。
     *
     * 对应的 SQL：SELECT COUNT(1) FROM medication_orders mo JOIN doctor_nurse_relations r ON r.doctor_id = mo.doctor_id WHERE mo.order_id = #{orderId} AND r.nurse_id = #{nurseId}
     *
     * @param orderId 处方订单唯一标识ID
     * @param nurseId 护士唯一标识ID
     * @return 匹配数量，0表示该护士无权处理，大于0表示有权处理
     */
    @Select("SELECT COUNT(1) FROM medication_orders mo " +
            "JOIN doctor_nurse_relations r ON r.doctor_id = mo.doctor_id " +
            "WHERE mo.order_id = #{orderId} AND r.nurse_id = #{nurseId}")
    int countOrderAssignedToNurse(@Param("orderId") Long orderId, @Param("nurseId") Long nurseId);

    /**
     * 统计某患者待取药的处方数量
     *
     * 用于提示患者还有多少处方未取药。条件：订单状态为"待取药"且取药状态为"未取药"或"待取药"。
     *
     * 对应的 SQL：SELECT COUNT(1) FROM medication_orders WHERE patient_id = #{patientId} AND status = '待取药' AND pickup_status IN ('未取药', '待取药')
     *
     * @param patientId 患者唯一标识ID
     * @return 待取药的处方数量
     */
    @Select("SELECT COUNT(1) FROM medication_orders " +
            "WHERE patient_id = #{patientId} " +
            "AND status = '待取药' AND pickup_status IN ('未取药', '待取药')")
    int countPendingPickupByPatientId(@Param("patientId") Long patientId);

    /**
     * 统计某患者在指定时间段内的药品费用总和
     *
     * 通过 JOIN order_detail 表汇总所有处方明细的小计金额（subtotal）。
     * 使用 COALESCE 确保无数据时返回 0 而非 NULL。
     * 用于费用结算和报表统计。
     *
     * 对应的 SQL：SELECT COALESCE(SUM(od.subtotal), 0) FROM medication_orders mo JOIN order_detail od ON od.order_id = mo.order_id WHERE mo.patient_id = #{patientId} AND mo.order_date BETWEEN #{startAt} AND #{endAt}
     *
     * @param patientId 患者唯一标识ID
     * @param startAt   统计起始时间
     * @param endAt     统计截止时间
     * @return 时间段内的药品费用总和（BigDecimal 类型，保证精度）
     */
    @Select("SELECT COALESCE(SUM(od.subtotal), 0) " +
            "FROM medication_orders mo " +
            "JOIN order_detail od ON od.order_id = mo.order_id " +
            "WHERE mo.patient_id = #{patientId} " +
            "AND mo.order_date BETWEEN #{startAt} AND #{endAt}")
    BigDecimal sumMedicationCostByPatientBetween(@Param("patientId") Long patientId,
                                                 @Param("startAt") LocalDateTime startAt,
                                                 @Param("endAt") LocalDateTime endAt);

    /**
     * 更新指定处方的订单状态
     *
     * 对应的 SQL：UPDATE medication_orders SET status = #{status} WHERE order_id = #{orderId}
     *
     * @param orderId 处方订单唯一标识ID
     * @param status  新状态字符串（如："待取药"、"已取药"、"已取消"）
     */
    @Update("UPDATE medication_orders SET status = #{status} WHERE order_id = #{orderId}")
    void updateStatus(@Param("orderId") Long orderId, @Param("status") String status);

    /**
     * 同时更新指定处方的订单状态和取药状态
     *
     * 对应的 SQL：UPDATE medication_orders SET status = #{status}, pickup_status = #{pickupStatus} WHERE order_id = #{orderId}
     *
     * @param orderId       处方订单唯一标识ID
     * @param status        订单状态
     * @param pickupStatus  取药状态（如："未取药"、"待取药"、"已取药"）
     * @return 被更新的记录数量
     */
    @Update("UPDATE medication_orders SET status = #{status}, pickup_status = #{pickupStatus} " +
            "WHERE order_id = #{orderId}")
    int updateOrderAndPickupStatus(@Param("orderId") Long orderId,
                                   @Param("status") String status,
                                   @Param("pickupStatus") String pickupStatus);

    /**
     * 护士确认取药，更新处方状态、取药状态、取药护士和取药时间
     *
     * 这是护士端"确认取药"操作的核心方法，一次性更新四个字段确保操作的原子性。
     * 对应的 SQL：UPDATE medication_orders SET status = #{status}, pickup_status = #{pickupStatus}, pickup_nurse_id = #{nurseId}, pickup_time = #{pickupTime} WHERE order_id = #{orderId}
     *
     * @param orderId       处方订单唯一标识ID
     * @param status        更新后的订单状态
     * @param pickupStatus  更新后的取药状态
     * @param nurseId       执行取药操作的护士ID
     * @param pickupTime    取药时间
     * @return 被更新的记录数量
     */
    @Update("UPDATE medication_orders SET status = #{status}, pickup_status = #{pickupStatus}, " +
            "pickup_nurse_id = #{nurseId}, pickup_time = #{pickupTime} WHERE order_id = #{orderId}")
    int updatePickupByNurse(@Param("orderId") Long orderId,
                            @Param("status") String status,
                            @Param("pickupStatus") String pickupStatus,
                            @Param("nurseId") Long nurseId,
                            @Param("pickupTime") LocalDateTime pickupTime);

    /**
     * 将指定预约关联的处方的 appointment_id 字段置为 NULL
     *
     * 用于预约取消时解除处方与预约的关联。
     * 对应的 SQL：UPDATE medication_orders SET appointment_id = NULL WHERE appointment_id = #{appointmentId}
     *
     * @param appointmentId 预约唯一标识ID
     * @return 被更新的记录数量
     */
    @Update("UPDATE medication_orders SET appointment_id = NULL WHERE appointment_id = #{appointmentId}")
    int clearAppointmentId(@Param("appointmentId") Long appointmentId);

    /**
     * 删除指定患者的所有处方订单（物理删除，用于账户注销时的数据清理）
     *
     * 对应的 SQL：DELETE FROM medication_orders WHERE patient_id = #{patientId}
     *
     * @param patientId 患者唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM medication_orders WHERE patient_id = #{patientId}")
    int deleteByPatientId(@Param("patientId") Long patientId);

    /**
     * 删除指定医生的所有处方订单（物理删除，用于账户注销时的数据清理）
     *
     * 对应的 SQL：DELETE FROM medication_orders WHERE doctor_id = #{doctorId}
     *
     * @param doctorId 医生唯一标识ID
     * @return 被删除的记录数量
     */
    @Delete("DELETE FROM medication_orders WHERE doctor_id = #{doctorId}")
    int deleteByDoctorId(@Param("doctorId") Long doctorId);
}
