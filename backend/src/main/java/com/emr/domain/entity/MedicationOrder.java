package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 药品订单（处方单）实体类
 * <p>
 * 对应数据库表 medication_orders，记录医生为患者开具的处方药物订单。
 * 一个订单可以包含多种药品（通过 OrderDetail 关联），订单金额由所有明细金额汇总。
 * 状态流转：待取药 -> 取药中 -> 已取药。
 * (任务书类图 MedicationOrder)
 * <p>
 * 核心属性: orderId（主键）, patientId, doctorId, departmentId, pharmacyId,
 *           appointmentId, medicalRecordId, orderDate, orderPrice, totalPrice,
 *           status（订单状态）, pickupStatus（取药状态）
 * <p>
 * 业务方法: calculateTotalPrice（计算订单总金额）,
 *           getOrderByPatientId（按患者查询订单）,
 *           getOrderByPatientName（按患者姓名查询订单）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("medication_orders")
public class MedicationOrder {

    /**
     * 订单主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long orderId;

    /**
     * 患者ID，关联 patients 表
     */
    @TableField("patient_id")
    private Long patientId;

    /**
     * 开具处方的医生ID，关联 doctors 表
     */
    @TableField("doctor_id")
    private Long doctorId;

    /**
     * 科室ID，关联 department 表
     */
    @TableField("department_id")
    private Long departmentId;

    /**
     * 发药药房ID，关联 pharmacies 表
     */
    @TableField("pharmacy_id")
    private Long pharmacyId;

    /**
     * 关联的预约ID，关联 appointments 表
     */
    @TableField("appointment_id")
    private Long appointmentId;

    /**
     * 关联的病历ID，关联 medical_records 表
     */
    @TableField("medical_record_id")
    private Long medicalRecordId;

    /**
     * 订单创建日期时间
     */
    @TableField("order_date")
    private LocalDateTime orderDate;

    /**
     * 订单原价（药品单价总和）
     */
    @TableField("order_price")
    private Double orderPrice;

    /**
     * 订单总价（可能含折扣调整后的最终价格）
     */
    @TableField("total_price")
    private Double totalPrice;

    /**
     * 订单状态（如：待取药、已取药、已取消）
     */
    private String status;

    /**
     * 取药状态（如：未取药、已取药）
     */
    @TableField("pickup_status")
    private String pickupStatus;

    /**
     * 取药护士ID，负责发药的护士，关联 nurses 表
     */
    @TableField("pickup_nurse_id")
    private Long pickupNurseId;

    /**
     * 取药时间，患者实际取药的时间
     */
    @TableField("pickup_time")
    private LocalDateTime pickupTime;

    // ===== 以下字段为数据库表中不存在的临时展示字段 =====

    /**
     * 患者姓名（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String patientName;

    /**
     * 医生姓名（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String doctorName;

    /**
     * 科室名称（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String departmentName;

    /**
     * 药房名称（非数据库字段，用于列表展示）
     */
    @TableField(exist = false)
    private String pharmacyName;

    /**
     * 药房位置（非数据库字段，用于指引患者取药）
     */
    @TableField(exist = false)
    private String pharmacyLocation;

    /**
     * 取药护士姓名（非数据库字段，用于展示）
     */
    @TableField(exist = false)
    private String pickupNurseName;

    /**
     * 计算订单总金额
     * <p>
     * 将所有订单明细的金额汇总，返回订单的总价。
     * 若 totalPrice 为空则返回 0。
     *
     * @return 订单总金额（BigDecimal 精度）
     */
    public BigDecimal calculateTotalPrice() {
        return totalPrice != null ? BigDecimal.valueOf(totalPrice) : BigDecimal.ZERO;
    }

    /**
     * 按患者ID查询处方单
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param patientId 患者ID
     * @return 药品订单列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<MedicationOrder> getOrderByPatientId(Long patientId) {
        return List.of();
    }

    /**
     * 按患者姓名查询处方单
     * <p>
     * 领域方法，支持模糊匹配。实际查询逻辑由 Service 层完成。
     *
     * @param patientName 患者姓名
     * @return 药品订单列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<MedicationOrder> getOrderByPatientName(String patientName) {
        return List.of();
    }
}
