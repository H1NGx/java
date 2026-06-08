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
 * 患者实体类
 * <p>
 * 对应数据库表 patients，记录患者的基本信息。
 * 患者是系统的主要服务对象，可以：预约挂号、查询病历、查询处方、注销账户等。
 * (文档 图39: Patient)
 * <p>
 * 核心属性: patientId（主键）, name, age, gender, contact, idCard
 * <p>
 * 业务方法: createAppointment（创建预约）, queryMyAppointments（查看我的预约）,
 *           deleteMyAppointment（取消预约）, queryMyMedicalRecords（查看病历）,
 *           queryMyMedicationOrders（查看处方单）, cancelAccount（注销账户）,
 *           bindAccount（绑定账户）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@TableName("patients")
public class Patient {

    /**
     * 患者主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long patientId;

    /**
     * 患者姓名
     */
    private String name;

    /**
     * 患者年龄
     */
    private Integer age;

    /**
     * 患者性别（男/女）
     */
    private String gender;

    /**
     * 患者联系电话
     */
    private String contact;

    /**
     * 身份证号码，唯一标识患者身份
     */
    @TableField("id_card")
    private String idCard;

    // ===== 以下字段为数据库表中不存在的临时展示字段 =====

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
     * 全参构造方法
     * <p>
     * 用于根据核心字段创建患者对象。
     *
     * @param patientId 患者ID
     * @param name      姓名
     * @param age       年龄
     * @param gender    性别
     * @param contact   联系电话
     * @param idCard    身份证号
     */
    public Patient(Long patientId, String name, Integer age, String gender,
                   String contact, String idCard) {
        this.patientId = patientId;
        this.name = name;
        this.age = age;
        this.gender = gender;
        this.contact = contact;
        this.idCard = idCard;
    }

    /**
     * 创建预约挂号
     * <p>
     * 患者选择医生和科室后，创建一个新的预约记录，预约时间由患者指定。
     * 初始状态设为"待就诊"。
     *
     * @param patientId       患者ID
     * @param doctorId        医生ID
     * @param departmentId    科室ID
     * @param appointmentDate 预约时间
     * @return 新创建的 Appointment 对象
     */
    public Appointment createAppointment(Long patientId, Long doctorId, Long departmentId,
                                          LocalDateTime appointmentDate) {
        Appointment appointment = new Appointment();
        appointment.setPatientId(patientId);
        appointment.setDoctorId(doctorId);
        appointment.setDepartmentId(departmentId);
        appointment.setAppointmentDate(appointmentDate);
        appointment.setStatus("待就诊");
        return appointment;
    }

    /**
     * 查询我的预约列表
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param patientId 患者ID
     * @return 预约列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<Appointment> queryMyAppointments(Long patientId) {
        return List.of();
    }

    /**
     * 取消预约
     * <p>
     * 患者取消指定的预约挂号。实际执行逻辑由 Service 层完成。
     *
     * @param appointmentId 预约ID
     */
    public void deleteMyAppointment(Long appointmentId) {
    }

    /**
     * 查询我的医疗记录（病历）
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param patientId 患者ID
     * @return 医疗记录列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<MedicalRecord> queryMyMedicalRecords(Long patientId) {
        return List.of();
    }

    /**
     * 查询我的处方单
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @param patientId 患者ID
     * @return 药品订单列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<MedicationOrder> queryMyMedicationOrders(Long patientId) {
        return List.of();
    }

    /**
     * 注销账户
     * <p>
     * 患者注销自己的系统账户。需要输入密码验证身份。
     * 实际执行逻辑由 Service 层完成。
     *
     * @param patientId 患者ID
     * @param password  账户密码（用于身份验证）
     */
    public void cancelAccount(Long patientId, String password) {
    }

    /**
     * 绑定账户
     * <p>
     * 将患者信息与登录账户进行关联。
     * 实际执行逻辑由 Service 层完成。
     *
     * @param patientId 患者ID
     * @param accountId 账户ID
     */
    public void bindAccount(Long patientId, Long accountId) {
    }
}
