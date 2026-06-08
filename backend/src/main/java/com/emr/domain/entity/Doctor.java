package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 医生实体类
 * <p>
 * 对应数据库表 doctors，记录医生的基本信息。
 * 医生是核心业务角色，可以：创建医疗记录、开具处方、安排住院/出院、查看预约等。
 * (文档 图39: Doctor)
 * <p>
 * 核心属性: doctorId（主键）, departmentId（所属科室）, name, age, gender, contact, idCard
 * <p>
 * 业务方法: createMedicalRecord（创建病历）, createMedicationOrder（开处方单）,
 *           queryDailyAppointments（查询当日预约）, handlePatientAdmission（安排入院）,
 *           handlePatientDischarge（办理出院）, bindAccount（绑定账户）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@TableName("doctors")
public class Doctor {

    /**
     * 医生主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long doctorId;

    /**
     * 所属科室ID，关联 department 表
     */
    @TableField("department_id")
    private Long departmentId;

    /**
     * 医生姓名
     */
    private String name;

    /**
     * 医生年龄
     */
    private Integer age;

    /**
     * 医生性别（男/女）
     */
    private String gender;

    /**
     * 医生联系电话
     */
    private String contact;

    /**
     * 身份证号码，唯一标识医生身份
     */
    @TableField("id_card")
    private String idCard;

    // ===== 以下字段为数据库表中不存在的临时展示字段 =====

    /**
     * 科室名称（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String departmentName;

    /**
     * 关联的账户ID（非数据库字段，用于查询时关联账户信息）
     */
    @TableField(exist = false)
    private Long accountId;

    /**
     * 登录用户名（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String username;

    /**
     * 登录状态（非数据库字段，如：在线/离线）
     */
    @TableField(exist = false)
    private String loginStatus;

    /**
     * 关联护士的ID列表（非数据库字段，通过 DoctorNurseRelation 关联）
     */
    @TableField(exist = false)
    private List<Long> nurseIds;

    /**
     * 关联护士姓名，逗号分隔多个姓名（非数据库字段，用于前端展示）
     */
    @TableField(exist = false)
    private String nurseNames;

    /**
     * 全参构造方法
     * <p>
     * 用于根据核心字段创建医生对象。
     *
     * @param doctorId     医生ID
     * @param departmentId 科室ID
     * @param name         姓名
     * @param age          年龄
     * @param gender       性别
     * @param contact      联系电话
     * @param idCard       身份证号
     */
    public Doctor(Long doctorId, Long departmentId, String name, Integer age,
                  String gender, String contact, String idCard) {
        this.doctorId = doctorId;
        this.departmentId = departmentId;
        this.name = name;
        this.age = age;
        this.gender = gender;
        this.contact = contact;
        this.idCard = idCard;
    }

    /**
     * 创建医疗记录（病历）
     * <p>
     * 医生根据诊断结果，为患者创建一份新的医疗记录，包含诊断、治疗方案和处方内容。
     * 记录时间自动设置为当前系统时间。
     *
     * @param patientId          患者ID
     * @param doctorId           医生ID
     * @param diagnosis          诊断结果
     * @param treatmentPlan      治疗方案
     * @param prescriptionContent 处方内容
     * @param admissionId        入院记录ID（可选，如果涉及住院）
     * @return 新创建的 MedicalRecord 对象
     */
    public MedicalRecord createMedicalRecord(Long patientId, Long doctorId, String diagnosis,
                                              String treatmentPlan, String prescriptionContent,
                                              Long admissionId) {
        MedicalRecord record = new MedicalRecord();
        record.setPatientId(patientId);
        record.setDoctorId(doctorId);
        record.setRecordDate(LocalDateTime.now());
        record.setDiagnosis(diagnosis);
        record.setTreatmentPlan(treatmentPlan);
        record.setPrescriptionContent(prescriptionContent);
        record.setAdmissionId(admissionId);
        return record;
    }

    /**
     * 创建药品订单（处方单）
     * <p>
     * 医生为患者开具处方，生成一个药品订单。订单初始状态为"待取药"，初始价格为0，
     * 实际价格在添加订单明细后通过 calculateTotalPrice 计算。
     *
     * @param patientId    患者ID
     * @param doctorId     医生ID
     * @param pharmacyId   药房ID
     * @param departmentId 科室ID
     * @return 新创建的 MedicationOrder 对象
     */
    public MedicationOrder createMedicationOrder(Long patientId, Long doctorId,
                                                  Long pharmacyId, Long departmentId) {
        MedicationOrder order = new MedicationOrder();
        order.setPatientId(patientId);
        order.setDoctorId(doctorId);
        order.setPharmacyId(pharmacyId);
        order.setDepartmentId(departmentId);
        order.setOrderDate(LocalDateTime.now());
        order.setOrderPrice(0.0);
        order.setTotalPrice(0.0);
        order.setStatus("待取药");
        order.setPickupStatus("未取药");
        return order;
    }

    /**
     * 查询医生的当日预约列表
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param doctorId 医生ID
     * @return 当天预约列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<Appointment> queryDailyAppointments(Long doctorId) {
        return List.of();
    }

    /**
     * 查询医生的所有药品订单
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param doctorId 医生ID
     * @return 药品订单列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<MedicationOrder> queryAllMedicationOrders(Long doctorId) {
        return List.of();
    }

    /**
     * 查询医生的所有医疗记录
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param doctorId 医生ID
     * @return 医疗记录列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<MedicalRecord> queryAllMedicalRecords(Long doctorId) {
        return List.of();
    }

    /**
     * 办理患者入院
     * <p>
     * 医生根据患者病情需要，安排患者住院治疗。创建一条入院记录，状态设为"住院中"。
     * 入院时间自动设为当前系统时间。
     *
     * @param patientId 患者ID
     * @param wardId    分配的病房ID
     * @param reason    入院原因/诊断说明
     * @return 新创建的 AdmissionRecord 对象
     */
    public AdmissionRecord handlePatientAdmission(Long patientId, Long wardId, String reason) {
        AdmissionRecord record = new AdmissionRecord();
        record.setPatientId(patientId);
        record.setWardId(wardId);
        record.setAdmissionDate(LocalDateTime.now());
        record.setAdmissionReason(reason);
        record.setStatus("住院中");
        return record;
    }

    /**
     * 办理患者出院
     * <p>
     * 医生确认患者病情好转或治愈后，办理出院手续，设置出院时间和状态。
     *
     * @param admissionId   入院记录ID
     * @param dischargeDate 出院日期时间
     * @return 更新了出院信息的 AdmissionRecord 对象
     */
    public AdmissionRecord handlePatientDischarge(Long admissionId, LocalDateTime dischargeDate) {
        AdmissionRecord record = new AdmissionRecord();
        record.setAdmissionId(admissionId);
        record.setDischargeDate(dischargeDate);
        record.setStatus("已出院");
        return record;
    }

    /**
     * 绑定账户
     * <p>
     * 将医生信息与登录账户进行关联。
     *
     * @param doctorId  医生ID
     * @param accountId 账户ID
     */
    public void bindAccount(Long doctorId, Long accountId) {
        this.doctorId = doctorId;
    }
}
