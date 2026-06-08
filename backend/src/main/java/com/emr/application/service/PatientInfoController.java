package com.emr.application.service;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.Patient;
import com.emr.domain.entity.PatientAccount;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.PatientAccountMapper;
import com.emr.infrastructure.mapper.PatientMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 患者信息控制类 —— 应用层服务，为患者端提供个人信息管理和账户注销功能。
 *
 * 在系统架构中的角色：
 * - 属于 application 层（应用服务层），服务于患者端的"个人中心"界面
 * - 协调 Patient（基础信息）和 PatientAccount（账户凭证）两个实体的修改
 * - 负责账户注销时的关联数据清理（取消待就诊和已签到的预约）
 *
 * 核心业务能力：
 * - updateUserInfo：修改联系方式或/和登录密码（支持部分更新）
 * - deleteAccount：注销账户并取消关联的未完成预约
 * - verifyPassword：密码验证
 *
 * 涉及文档：任务书修改个人信息/注销账户活动图
 *
 * 主要方法: updateUserInfo（修改个人信息）、deleteAccount（注销账户）、
 *           verifyPassword（验证密码）
 */
@Service
@RequiredArgsConstructor
public class PatientInfoController {

    /** 患者基础信息数据访问 */
    private final PatientMapper patientMapper;
    /** 患者账户数据访问 */
    private final PatientAccountMapper patientAccountMapper;
    /** 预约数据访问 */
    private final AppointmentMapper appointmentMapper;

    /**
     * 修改患者个人信息 —— 支持单独修改联系方式或/和登录密码。
     *
     * 业务场景：患者在个人中心修改手机号、邮箱等联系方式，或修改登录密码。
     *
     * 更新策略（部分更新）：
     * - 联系方式：仅当传入的 newContact 非空时才会更新，为空则保持原值
     * - 登录密码：仅当传入的 newPassword 非空时才会更新，需要验证原密码
     *            （防止他人非法修改）
     * - 两个字段相互独立，可以只改其中一项
     *
     * @param patientId   患者ID
     * @param newContact  新联系方式（可为 null，为 null 时不更新此项）
     * @param oldPassword 原密码（修改密码时进行验证，否则任意值均可）
     * @param newPassword 新密码（可为 null，为 null 时不更新此项）
     * @return ActionResult
     *         - 成功："个人信息修改成功"
     *         - 失败：患者不存在、账户不存在、原密码错误等
     *
     * 事务说明：联系方式更新和密码更新在同一个事务中，确保部分更新的原子性。
     *
     * 关键决策点：
     * - 修改联系方式不需要密码验证（低风险操作）
     * - 修改密码必须验证原密码（防止未授权修改）
     * - 两个操作独立且非联动，方便用户单独修改任一信息
     */
    @Transactional
    public ActionResult updateUserInfo(Long patientId, String newContact, String oldPassword, String newPassword) {
        // === 查找患者基础信息 ===
        Patient patient = patientMapper.getByPatientId(patientId);
        if (patient == null) return ActionResult.fail("患者信息不存在");

        // === 更新联系方式（低风险操作，无需验证密码）===
        if (newContact != null && !newContact.trim().isEmpty()) {
            patient.setContact(newContact.trim());
            patientMapper.updateById(patient);
        }

        // === 更新登录密码（高风险操作，需要验证原密码）===
        if (newPassword != null && !newPassword.trim().isEmpty()) {
            PatientAccount account = patientAccountMapper.getByPatientId(patientId);
            if (account == null) return ActionResult.fail("账户信息不存在");
            // 密码修改前的原密码验证
            if (!verifyPassword(account, oldPassword)) {
                return ActionResult.fail("原密码错误");
            }
            // 密码重置方法会验证新旧密码一致性并更新
            account.resetPassword(oldPassword, newPassword);
            patientAccountMapper.updateById(account);
        }

        return ActionResult.ok("个人信息修改成功");
    }

    /**
     * 注销患者账户 —— 取消未完成的预约后删除账户记录。
     *
     * 业务场景：患者因故需要注销系统账户。
     *
     * 业务流程：
     * 1. 根据 patientId 查找账户，验证存在
     * 2. 验证密码（防止误操作或恶意注销）
     * 3. 批量取消该患者的全部未完成预约（状态为"待就诊"或"已签到" → "已取消"）
     * 4. 删除账户记录（仅删除登录凭证，患者基础信息和历史诊疗记录保留）
     *
     * @param patientId 患者ID
     * @param password  账户密码（用于身份验证）
     * @return ActionResult
     *         - 成功："账号注销成功，历史医疗记录已保留"
     *         - 失败：账户不存在、密码错误等
     *
     * 关键决策点：
     * - 只取消"待就诊"和"已签到"的预约，不取消"已完成"等历史预约
     * - 仅删除 patient_account 表记录，patient 表记录保留（历史引用需要）
     * - 使用 UpdateWrapper 批量更新预约状态，提高效率
     */
    @Transactional
    public ActionResult deleteAccount(Long patientId, String password) {
        // 第一步：查找账户并验证存在性
        PatientAccount account = patientAccountMapper.getByPatientId(patientId);
        if (account == null) return ActionResult.fail("账户不存在");
        // 第二步：密码验证
        if (!verifyPassword(account, password)) return ActionResult.fail("密码验证失败");

        // 第三步：批量取消未完成的预约
        // 使用 MyBatis-Plus 的 UpdateWrapper 构建条件更新
        // WHERE patient_id = ? AND status IN ('待就诊', '已签到') SET status = '已取消'
        appointmentMapper.update(null, new UpdateWrapper<Appointment>()
                .eq("patient_id", patientId)
                .in("status", "待就诊", "已签到")
                .set("status", "已取消"));

        // 第四步：删除账户记录
        patientAccountMapper.deleteById(account.getAccountId());

        return ActionResult.ok("账号注销成功，历史医疗记录已保留");
    }

    /**
     * 验证患者密码 —— 调用实体对象的 verifyPassword 方法进行密码比对。
     *
     * 安全校验层：在业务方法执行前验证用户身份。
     *
     * @param account  患者账户实体
     * @param password 待验证的密码（明文，与账户中存储的密文进行比对）
     * @return true=密码正确，false=密码错误或账户为null
     */
    public boolean verifyPassword(PatientAccount account, String password) {
        return account != null && account.verifyPassword(password);
    }
}
