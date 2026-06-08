package com.emr.application.service;

import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.AdmissionRecord;
import com.emr.domain.entity.AdmissionNurseRelation;
import com.emr.domain.entity.Appointment;
import com.emr.domain.entity.Doctor;
import com.emr.domain.entity.Drug;
import com.emr.domain.entity.MedicalRecord;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.OrderDetail;
import com.emr.domain.entity.Patient;
import com.emr.domain.entity.Ward;
import com.emr.infrastructure.mapper.AdmissionRecordMapper;
import com.emr.infrastructure.mapper.AdmissionNurseRelationMapper;
import com.emr.infrastructure.mapper.AppointmentMapper;
import com.emr.infrastructure.mapper.DoctorMapper;
import com.emr.infrastructure.mapper.DoctorNurseRelationMapper;
import com.emr.infrastructure.mapper.DrugMapper;
import com.emr.infrastructure.mapper.MedicalRecordMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import com.emr.infrastructure.mapper.PatientMapper;
import com.emr.infrastructure.mapper.WardMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 医生治疗控制类 —— 应用层核心服务，协调医生诊疗过程中的全部业务操作。
 *
 * 在系统架构中的角色：
 * - 属于 application 层（应用服务层），是医生端的核心业务枢纽
 * - 串联"诊断→开药→住院→出院"全链路业务流程
 * - 协调多个领域实体（Appointment、MedicalRecord、MedicationOrder、AdmissionRecord等）
 * - 确保各业务操作之间的数据一致性和业务规则完整性
 *
 * 核心业务能力：
 * - prescribeDrug：诊断开方（含住院决策），是整个诊疗流程的入口
 * - createMedicationOrder：创建药品订单，关联预约和诊疗记录
 * - updateAdmissionRecord / updateBedStatus：住院/出院管理
 * - checkMedicationStock / changeMedicationStock：药品库存管理
 *
 * 涉及文档：任务书诊断/开药品订单/住院与出院相关顺序图
 *
 * 主要方法: prescribeDrug（诊断开方主流程）、createMedicationOrder（创建药品订单，多个重载）、
 *           updateAdmissionRecord（更新住院记录）、updateBedStatus（床位占用/释放）、
 *           checkMedicationStock（药品库存检查）、changeMedicationStock（药品库存扣减）、
 *           createMedicalRecord（创建诊疗记录）、createOrderDetail（创建订单明细）
 */
@Service
@RequiredArgsConstructor
public class DoctorTreatmentController {

    /** 预约数据访问 */
    private final AppointmentMapper appointmentMapper;
    /** 诊疗记录（病历）数据访问 */
    private final MedicalRecordMapper medicalRecordMapper;
    /** 住院记录数据访问 */
    private final AdmissionRecordMapper admissionRecordMapper;
    /** 住院-护士关联数据访问 */
    private final AdmissionNurseRelationMapper admissionNurseRelationMapper;
    /** 药品订单数据访问 */
    private final MedicationOrderMapper medicationOrderMapper;
    /** 订单明细数据访问 */
    private final OrderDetailMapper orderDetailMapper;
    /** 病房数据访问 */
    private final WardMapper wardMapper;
    /** 药品数据访问 */
    private final DrugMapper drugMapper;
    /** 医生基础信息数据访问 */
    private final DoctorMapper doctorMapper;
    /** 医生-护士关联关系数据访问 */
    private final DoctorNurseRelationMapper doctorNurseRelationMapper;
    /** 患者基础信息数据访问 */
    private final PatientMapper patientMapper;

    /**
     * 诊断开方主流程 —— 医生完成诊断、书写处方、决定是否收治住院的入口方法。
     *
     * 业务场景：医生对患者的预约进行就诊，填写诊断结果和治疗方案，
     *          根据病情决定是否需要住院治疗。
     *
     * 业务流程（按执行顺序）：
     * 1. 参数完整性校验：patientId、doctorId、appointmentId 不可为空
     * 2. 实体存在性校验：患者、医生、预约均需存在
     * 3. 预约匹配性校验：预约中的医生和患者必须与当前操作一致
     * 4. 预约状态校验：已取消的预约不可操作，只有"就诊中"状态可以开具诊疗记录
     * 5. 重复开诊校验：同一预约不能重复开具诊疗记录
     * 6. 诊断内容校验：diagnosis 不能为空
     * 7. 住院处理（如果 needAdmission = true）：
     *    a. 校验病房存在且有可用床位
     *    b. 创建住院记录（AdmissionRecord）
     *    c. 分配住院护士（根据医生-护士关联关系）
     *    d. 扣减病房可用床位数
     * 8. 创建诊疗记录（MedicalRecord），状态设为"就诊中"或"住院中"
     * 9. 更新预约状态为"就诊中"或"住院中"
     *
     * @param patientId          患者ID
     * @param doctorId           医生ID
     * @param appointmentId      预约ID
     * @param diagnosis          诊断结果（必填）
     * @param treatmentPlan      治疗方案/医嘱
     * @param prescriptionContent 处方内容（用药说明等）
     * @param needAdmission      是否需要住院
     * @param wardId             目标病房ID（needAdmission=true时必填）
     * @param wardType           病房类型（如双人间、单人间等）
     * @return ActionResult
     *         - 成功：data 中包含 "recordId"（新创建的诊疗记录ID）
     *         - 失败：message 中包含具体的失败原因
     *
     * 关键决策点：
     * - needAdmission 标志决定是否走住院分支，住院操作在诊疗记录创建之前执行
     * - 预约状态必须为"就诊中"（由护士签到后进入），这一前置条件确保就诊有护士参与
     * - 一个预约只能开具一条诊疗记录，防止数据重复
     */
    @Transactional
    public ActionResult prescribeDrug(Long patientId, Long doctorId, Long appointmentId,
                                       String diagnosis, String treatmentPlan,
                                       String prescriptionContent, boolean needAdmission,
                                       Long wardId, String wardType) {
        // === 第一步：参数完整性校验 ===
        if (patientId == null || doctorId == null || appointmentId == null) {
            return ActionResult.fail("诊疗信息不完整");
        }
        // === 第二步：实体存在性校验 ===
        Patient patient = patientMapper.selectById(patientId);
        if (patient == null) return ActionResult.fail("患者不存在");
        Doctor doctor = doctorMapper.selectById(doctorId);
        if (doctor == null) return ActionResult.fail("医生不存在");
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        // === 第三步：预约与医患匹配校验 ===
        if (!doctorId.equals(appointment.getDoctorId()) || !patientId.equals(appointment.getPatientId())) {
            return ActionResult.fail("预约信息与当前医生/患者不匹配");
        }
        // === 第四步：预约状态流转校验 ===
        if ("已取消".equals(appointment.getStatus())) {
            return ActionResult.fail("已取消的预约不能开具诊疗记录");
        }
        if (!"就诊中".equals(appointment.getStatus())) {
            return ActionResult.fail("请先由护士完成签到并开始就诊");
        }
        // === 第五步：重复开诊校验 ===
        if (medicalRecordMapper.getRecordByAppointmentId(appointmentId) != null) {
            return ActionResult.fail("该预约已开具诊疗记录");
        }
        // === 第六步：诊断内容非空校验 ===
        if (isBlank(diagnosis)) return ActionResult.fail("诊断结果不能为空");

        // === 第七步：住院处理（条件分支）===
        Long admissionId = null;
        if (needAdmission) {
            // 7a. 病房存在性校验
            if (wardId == null) return ActionResult.fail("请选择病房");
            Ward ward = wardMapper.selectById(wardId);
            if (ward == null) return ActionResult.fail("病房不存在");
            // 7b. 可用床位校验
            if (ward.getAvailableBeds() == null || ward.getAvailableBeds() <= 0) {
                return ActionResult.fail("所选病房暂无可用床位");
            }

            // 7c. 创建住院记录
            AdmissionRecord admission = new AdmissionRecord();
            admission.setPatientId(patientId);
            admission.setWardId(wardId);
            admission.setAppointmentId(appointmentId);
            admission.setAdmissionDate(LocalDateTime.now());
            admission.setAdmissionReason(diagnosis);  // 诊断结果作为入院原因
            admission.setStatus("住院中");
            admissionRecordMapper.insert(admission);
            admissionId = admission.getAdmissionId();
            // 7d. 分配住院护士（根据医生-护士关联关系自动分配）
            assignAdmissionNurses(admissionId, doctorId);
            // 7e. 占用床位（扣减病房可用床位数）
            updateBedStatus(wardId, false);
        }

        // === 第八步：创建诊疗记录 ===
        MedicalRecord record = createMedicalRecord(patientId, doctorId, appointmentId, diagnosis,
                treatmentPlan, prescriptionContent, admissionId);
        record.setStatus(needAdmission ? "住院中" : "就诊中");
        record.setEndAt(null);  // 开始就诊时结束时间为空，表示治疗进行中
        medicalRecordMapper.insert(record);

        // === 第九步：更新预约状态（与诊疗记录状态同步）===
        appointmentMapper.updateStatus(appointmentId, needAdmission ? "住院中" : "就诊中");

        return ActionResult.ok("诊断提交成功", Map.of("recordId", record.getRecordId()));
    }

    /**
     * 创建药品订单（简化版） —— 为患者开具药品处方并生成订单。
     *
     * 此为便捷重载方法，内部调用完整版 createMedicationOrder，
     * appointmentId 和 medicalRecordId 均从上下文中自动推断。
     *
     * @param patientId    患者ID
     * @param doctorId     医生ID
     * @param pharmacyId   药房ID
     * @param departmentId 科室ID
     * @param drugItems    药品列表，每项包含 drugId（药品ID）和 quantity（数量）
     * @return ActionResult 包含订单ID或失败原因
     */
    @Transactional
    public ActionResult createMedicationOrder(Long patientId, Long doctorId, Long pharmacyId,
                                               Long departmentId, List<Map<String, Object>> drugItems) {
        return createMedicationOrder(patientId, doctorId, pharmacyId, departmentId, null, null, drugItems);
    }

    /**
     * 创建药品订单（核心版） —— 完整的药品订单创建流程，包含多层业务校验。
     *
     * 业务场景：医生在就诊或住院过程中为患者开具药品，生成药品订单供药房发药。
     *
     * 业务流程（按执行顺序）：
     * 1. 基础参数校验（patientId、doctorId、pharmacyId 非空，drugItems 非空）
     * 2. appointmentId 必填校验：开药必须关联正在就诊或住院的预约
     * 3. 患者和医生存在性校验
     * 4. 科室ID自动推断：如果未传入则使用医生所属科室
     * 5. 预约关联校验（如果 appointmentId 不为 null）：预约存在、匹配、状态为"就诊中"或"住院中"
     * 6. 诊疗记录关联策略（多级降级查找）：
     *    a. 如果传入了 medicalRecordId，直接使用并做匹配校验
     *    b. 如果仅有 appointmentId，通过预约查找关联的诊疗记录
     *    c. 如果都没有，查找该医患最近一条"就诊中"/"住院中"的诊疗记录
     *    d. 如果全部找不到，自动创建一个"药品订单"类型的诊疗记录
     * 7. 药品库存预检查：所有药品在创建订单前先检查库存，任一不足即整体拒绝
     * 8. 创建订单主记录（MedicationOrder），初始状态"待取药"
     * 9. 逐条创建订单明细（OrderDetail）并扣减药品库存
     * 10. 计算并更新订单总金额
     *
     * @param patientId       患者ID
     * @param doctorId        医生ID
     * @param pharmacyId      药房ID
     * @param departmentId    科室ID（可为null，自动从医生信息中获取）
     * @param appointmentId   关联的预约ID（必填，确保开药有就诊上下文）
     * @param medicalRecordId 关联的诊疗记录ID（可选，优先使用传入值）
     * @param drugItems       药品列表，每项包含 drugId 和 quantity
     * @return ActionResult 包含订单ID或失败原因
     *
     * 关键决策点：
     * - 诊疗记录关联采用多级降级策略，确保药品订单始终有诊疗上下文
     * - 库存检查在事务中提前执行，防止创建订单后才发现库存不足导致回滚
     * - 订单金额使用 BigDecimal 计算，避免浮点精度问题
     */
    @Transactional
    public ActionResult createMedicationOrder(Long patientId, Long doctorId, Long pharmacyId,
                                               Long departmentId, Long appointmentId, Long medicalRecordId,
                                               List<Map<String, Object>> drugItems) {
        // === 第一步：基础参数校验 ===
        if (patientId == null || doctorId == null || pharmacyId == null) {
            return ActionResult.fail("药品订单信息不完整");
        }
        if (drugItems == null || drugItems.isEmpty()) {
            return ActionResult.fail("请至少选择一种药品");
        }
        if (appointmentId == null) {
            return ActionResult.fail("开药必须关联正在就诊或住院的预约");
        }
        // === 第二步：实体存在性校验 ===
        Patient patient = patientMapper.selectById(patientId);
        if (patient == null) return ActionResult.fail("患者不存在");
        Doctor doctor = doctorMapper.selectById(doctorId);
        if (doctor == null) return ActionResult.fail("医生不存在");
        // === 第三步：科室ID自动推断 ===
        if (departmentId == null) departmentId = doctor.getDepartmentId();

        // === 第四步：预约关联校验 ===
        MedicalRecord appointmentRecord = null;
        if (appointmentId != null) {
            Appointment appointment = appointmentMapper.selectById(appointmentId);
            if (appointment == null) return ActionResult.fail("预约不存在");
            if (!doctorId.equals(appointment.getDoctorId()) || !patientId.equals(appointment.getPatientId())) {
                return ActionResult.fail("药品订单与预约信息不匹配");
            }
            // 只有"就诊中"和"住院中"两种进行中的状态才能开药
            if (!"就诊中".equals(appointment.getStatus()) && !"住院中".equals(appointment.getStatus())) {
                return ActionResult.fail("只有就诊中或住院中的患者可以创建药品订单");
            }
            appointmentRecord = medicalRecordMapper.getRecordByAppointmentId(appointmentId);
            if (appointmentRecord == null) {
                return ActionResult.fail("请先写处方或诊疗记录，再创建药品订单");
            }
        }

        // === 第五步：诊疗记录关联（多级降级策略）===
        // 策略a：如果传入了 medicalRecordId，优先使用
        if (medicalRecordId == null && appointmentRecord != null) {
            medicalRecordId = appointmentRecord.getRecordId();
        }
        if (medicalRecordId != null) {
            MedicalRecord record = medicalRecordMapper.selectById(medicalRecordId);
            if (record == null) return ActionResult.fail("诊疗记录不存在");
            // 校验诊疗记录的归属
            if (!doctorId.equals(record.getDoctorId()) || !patientId.equals(record.getPatientId())) {
                return ActionResult.fail("药品订单与诊疗记录不匹配");
            }
            if (appointmentId != null && record.getAppointmentId() != null && !appointmentId.equals(record.getAppointmentId())) {
                return ActionResult.fail("药品订单与预约诊疗记录不匹配");
            }
            if (!"就诊中".equals(record.getStatus()) && !"住院中".equals(record.getStatus())) {
                return ActionResult.fail("已完成或已出院的诊疗记录不能再创建药品订单");
            }
        }
        // 策略b：通过 doctorId + patientId 查找最近一条进行中的记录
        if (medicalRecordId == null) {
            MedicalRecord latestRecord = medicalRecordMapper.getLatestRecordByPatientAndDoctor(patientId, doctorId);
            if (latestRecord != null) {
                medicalRecordId = latestRecord.getRecordId();
                if (appointmentId == null) appointmentId = latestRecord.getAppointmentId();
            }
        }
        // 策略c：找到记录后，再次做归属和状态校验
        if (medicalRecordId != null) {
            MedicalRecord record = medicalRecordMapper.selectById(medicalRecordId);
            if (record == null) return ActionResult.fail("诊疗记录不存在");
            if (!doctorId.equals(record.getDoctorId()) || !patientId.equals(record.getPatientId())) {
                return ActionResult.fail("药品订单与诊疗记录不匹配");
            }
            if (appointmentId != null && record.getAppointmentId() != null && !appointmentId.equals(record.getAppointmentId())) {
                return ActionResult.fail("药品订单与预约诊疗记录不匹配");
            }
            if (!"就诊中".equals(record.getStatus()) && !"住院中".equals(record.getStatus())) {
                return ActionResult.fail("已完成或已出院的诊疗记录不能再创建药品订单");
            }
        }
        // 策略d：完全找不到记录时，自动创建一个占位诊疗记录
        if (medicalRecordId == null) {
            MedicalRecord record = createMedicalRecord(patientId, doctorId, appointmentId,
                    "药品订单", null, "药品订单", null);
            record.setStatus("已完成");
            record.setEndAt(LocalDateTime.now());
            medicalRecordMapper.insert(record);
            medicalRecordId = record.getRecordId();
        }

        // === 第六步：药品库存预检查（在当前事务中提前校验，避免中途回滚）===
        for (Map<String, Object> item : drugItems) {
            Long drugId = parseLong(item.get("drugId"));
            Integer quantity = parseInteger(item.get("quantity"));
            if (drugId == null || quantity == null || quantity <= 0) {
                return ActionResult.fail("药品和数量不能为空");
            }
            Drug drug = drugMapper.selectById(drugId);
            if (drug == null) return ActionResult.fail("药品不存在: " + drugId);
            if (drug.getStock() == null || drug.getStock() < quantity) {
                return ActionResult.fail("药品库存不足: " + drug.getName());
            }
        }

        // === 第七步：创建订单主记录 ===
        MedicationOrder order = new MedicationOrder();
        order.setPatientId(patientId);
        order.setDoctorId(doctorId);
        order.setPharmacyId(pharmacyId);
        order.setDepartmentId(departmentId);
        order.setAppointmentId(appointmentId);
        order.setMedicalRecordId(medicalRecordId);
        order.setOrderDate(LocalDateTime.now());
        order.setOrderPrice(0.0);           // 初始为0，后续累加
        order.setTotalPrice(0.0);
        order.setStatus("待取药");          // 订单状态：等待患者取药
        order.setPickupStatus("未取药");     // 取药状态：尚未取药
        medicationOrderMapper.insert(order);

        // === 第八步：创建订单明细并扣减库存 ===
        BigDecimal totalPrice = BigDecimal.ZERO;
        for (Map<String, Object> item : drugItems) {
            Long drugId = parseLong(item.get("drugId"));
            Integer quantity = parseInteger(item.get("quantity"));
            Drug drug = drugMapper.selectById(drugId);
            // 计算该药品小计金额（单价 × 数量）
            BigDecimal subtotal = drug.getPrice().multiply(BigDecimal.valueOf(quantity));

            // 创建订单明细
            OrderDetail detail = createOrderDetail(order.getOrderId(), drugId, quantity, drug.getPrice().doubleValue());
            detail.setSubtotal(subtotal);
            orderDetailMapper.insert(detail);

            // 扣减药品库存（返回影响的记录数，如果为0则抛异常触发事务回滚）
            int changed = changeMedicationStock(drugId, quantity);
            if (changed <= 0) {
                throw new IllegalStateException("药品库存扣减失败: " + drug.getName());
            }
            totalPrice = totalPrice.add(subtotal);
        }

        // === 第九步：更新订单总金额 ===
        order.setOrderPrice(totalPrice.doubleValue());
        order.setTotalPrice(totalPrice.doubleValue());
        medicationOrderMapper.updateById(order);

        return ActionResult.ok("药品订单创建成功", Map.of("orderId", order.getOrderId()));
    }

    /**
     * 创建药品订单（带诊疗记录自动创建） —— 在没有诊疗记录时自动创建，然后再创建订单。
     *
     * 业务场景：医生在就诊过程中直接开药，系统自动生成诊疗记录后再创建药品订单。
     *          适用于医生同时填写诊断和开药的场景。
     *
     * 业务流程：
     * 1. 参数校验和实体存在性校验
     * 2. 预约关联校验：预约存在、匹配、状态为"就诊中"或"住院中"
     * 3. 诊疗记录查找/自动创建：
     *    a. 如果传入了 medicalRecordId，直接使用
     *    b. 否则根据 appointmentId 查找已有记录
     *    c. 如果都没有且提供了 diagnosis 和 treatmentPlan，自动创建新诊疗记录
     * 4. 对已有诊疗记录，如果传入了新的诊断/医嘱/处方，则更新记录
     * 5. 委托核心版 createMedicationOrder 完成订单创建
     *
     * @param patientId          患者ID
     * @param doctorId           医生ID
     * @param pharmacyId         药房ID
     * @param departmentId       科室ID
     * @param appointmentId      预约ID（必填）
     * @param medicalRecordId    诊疗记录ID（可选）
     * @param diagnosis          诊断结果（无记录时必填）
     * @param treatmentPlan      治疗方案（无记录时必填）
     * @param prescriptionContent 处方内容（可选，为空时自动填充"药品订单用药"）
     * @param drugItems          药品列表
     * @return ActionResult 包含订单ID或失败原因
     *
     * 与核心版 createMedicationOrder 的区别：
     * - 本方法在找不到诊疗记录时要求必须提供 diagnosis 和 treatmentPlan
     * - 支持对已有诊疗记录进行追加更新（追加诊断、治疗方案、处方内容）
     * - 诊疗记录的创建与药品订单创建在同一个事务中完成
     */
    @Transactional
    public ActionResult createMedicationOrder(Long patientId, Long doctorId, Long pharmacyId,
                                               Long departmentId, Long appointmentId, Long medicalRecordId,
                                               String diagnosis, String treatmentPlan, String prescriptionContent,
                                               List<Map<String, Object>> drugItems) {
        // === 第一步：基础参数校验 ===
        if (patientId == null || doctorId == null || pharmacyId == null) {
            return ActionResult.fail("药品订单信息不完整");
        }
        if (appointmentId == null) {
            return ActionResult.fail("开药必须关联正在就诊或住院的预约");
        }
        // === 第二步：实体存在性校验 ===
        Patient patient = patientMapper.selectById(patientId);
        if (patient == null) return ActionResult.fail("患者不存在");
        Doctor doctor = doctorMapper.selectById(doctorId);
        if (doctor == null) return ActionResult.fail("医生不存在");

        // === 第三步：预约关联校验 ===
        Appointment appointment = null;
        MedicalRecord record = null;
        if (appointmentId != null) {
            appointment = appointmentMapper.selectById(appointmentId);
            if (appointment == null) return ActionResult.fail("预约不存在");
            if (!doctorId.equals(appointment.getDoctorId()) || !patientId.equals(appointment.getPatientId())) {
                return ActionResult.fail("药品订单与预约信息不匹配");
            }
            if (!"就诊中".equals(appointment.getStatus()) && !"住院中".equals(appointment.getStatus())) {
                return ActionResult.fail("只有就诊中或住院中的患者可以创建药品订单");
            }
            record = medicalRecordMapper.getRecordByAppointmentId(appointmentId);
        }

        // === 第四步：诊疗记录查找/获取 ===
        if (medicalRecordId != null) {
            // 如果传入了 medicalRecordId，直接用其查找
            record = medicalRecordMapper.selectById(medicalRecordId);
            if (record == null) return ActionResult.fail("诊疗记录不存在");
            if (!doctorId.equals(record.getDoctorId()) || !patientId.equals(record.getPatientId())) {
                return ActionResult.fail("药品订单与诊疗记录不匹配");
            }
        }

        // === 第五步：无记录时自动创建 ===
        if (record == null) {
            // 必须提供诊断和医嘱才能创建新记录
            if (isBlank(diagnosis)) return ActionResult.fail("开药前请填写诊断");
            if (isBlank(treatmentPlan)) return ActionResult.fail("开药前请填写医嘱或治疗方案");
            record = createMedicalRecord(patientId, doctorId, appointmentId,
                    diagnosis.trim(), treatmentPlan.trim(), normalizePrescriptionContent(prescriptionContent), null);
            record.setStatus(appointment == null ? "就诊中" : appointment.getStatus());
            record.setEndAt(null);
            medicalRecordMapper.insert(record);
        } else {
            // === 第六步：已有诊疗记录的状态校验与内容追加更新 ===
            if (!"就诊中".equals(record.getStatus()) && !"住院中".equals(record.getStatus())) {
                return ActionResult.fail("已完成或已出院的诊疗记录不能再创建药品订单");
            }
            // 如果传入了新的诊断/医嘱/处方，追加更新到已有记录
            updateRecordAdvice(record, diagnosis, treatmentPlan, prescriptionContent);
        }

        // === 第七步：委托核心版完成订单创建 ===
        return createMedicationOrder(patientId, doctorId, pharmacyId, departmentId,
                appointmentId, record.getRecordId(), drugItems);
    }

    /**
     * 更新诊疗记录中的医嘱内容 —— 在不覆盖已有内容的前提下追加新的诊断、治疗方案和处方。
     *
     * 业务规则：只有传入非空值时才会更新对应字段，避免空值覆盖已有的有效内容。
     *           任一字段有变更即执行数据库更新。
     *
     * @param record             待更新的诊疗记录实体
     * @param diagnosis          新的诊断内容（可为空，为空则不更新）
     * @param treatmentPlan      新的治疗方案（可为空，为空则不更新）
     * @param prescriptionContent 新的处方内容（可为空，为空则不更新）
     */
    private void updateRecordAdvice(MedicalRecord record, String diagnosis, String treatmentPlan, String prescriptionContent) {
        boolean changed = false;
        if (!isBlank(diagnosis)) {
            record.setDiagnosis(diagnosis.trim());
            changed = true;
        }
        if (!isBlank(treatmentPlan)) {
            record.setTreatmentPlan(treatmentPlan.trim());
            changed = true;
        }
        if (!isBlank(prescriptionContent)) {
            record.setPrescriptionContent(prescriptionContent.trim());
            changed = true;
        }
        if (changed) {
            medicalRecordMapper.updateById(record);
        }
    }

    /**
     * 规范化处方内容 —— 当用户未填写处方内容时，自动填充默认值。
     *
     * 业务规则：处方内容可以为空（仅诊断不开药），但药品订单场景下需要一个占位描述。
     *
     * @param prescriptionContent 用户输入的处方内容
     * @return String 规范化后的处方内容，为空时返回 "药品订单用药"
     */
    private String normalizePrescriptionContent(String prescriptionContent) {
        return isBlank(prescriptionContent) ? "药品订单用药" : prescriptionContent.trim();
    }

    /**
     * 更新住院记录 —— 设置出院日期和状态（如"在院"→"已出院"）。
     *
     * 业务场景：护士或医生办理患者出院手续时调用。
     *
     * @param admissionRecordId 住院记录ID
     * @param dischargeDate     出院日期时间
     * @param status            目标状态（如"已出院"）
     * @return AdmissionRecord 更新后的住院记录实体，若记录不存在则返回 null
     */
    public AdmissionRecord updateAdmissionRecord(Long admissionRecordId, LocalDateTime dischargeDate, String status) {
        AdmissionRecord record = admissionRecordMapper.selectById(admissionRecordId);
        if (record != null) {
            record.setDischargeDate(dischargeDate);
            record.setStatus(status);
            admissionRecordMapper.updateById(record);
        }
        return record;
    }

    /**
     * 更新床位状态 —— 占用或释放病房中的一个床位。
     *
     * 业务场景：
     * - release=false：患者入院时占用一个床位（available_beds - 1）
     * - release=true：患者出院时释放一个床位（available_beds + 1）
     *
     * @param wardId  病房ID
     * @param release true=释放床位，false=占用床位
     */
    public void updateBedStatus(Long wardId, boolean release) {
        if (wardId == null) return;
        if (release) {
            wardMapper.releaseBed(wardId);    // 可用床位数 + 1
        } else {
            wardMapper.occupyBed(wardId);     // 可用床位数 - 1
        }
    }

    /**
     * 检查药品库存是否充足 —— 用于判断是否可以开具某个数量的药品。
     *
     * @param drugId   药品ID
     * @param quantity 需求数量
     * @return true=库存充足，false=库存不足或药品不存在
     */
    public boolean checkMedicationStock(Long drugId, Integer quantity) {
        Drug drug = drugMapper.selectById(drugId);
        return drug != null && drug.getStock() != null && drug.getStock() >= quantity;
    }

    /**
     * 创建诊疗记录实体（不含预约ID） —— 工厂方法，构建 MedicalRecord 对象。
     *
     * 此为便捷重载，appointmentId 设为 null。
     *
     * @param patientId          患者ID
     * @param doctorId           医生ID
     * @param diagnosis          诊断结果
     * @param treatmentPlan      治疗方案
     * @param prescriptionContent 处方内容
     * @param admissionId        住院记录ID（非住院则为null）
     * @return MedicalRecord 构建好的诊疗记录实体（未持久化）
     */
    public MedicalRecord createMedicalRecord(Long patientId, Long doctorId, String diagnosis,
                                              String treatmentPlan, String prescriptionContent,
                                              Long admissionId) {
        return createMedicalRecord(patientId, doctorId, null, diagnosis, treatmentPlan, prescriptionContent, admissionId);
    }

    /**
     * 创建诊疗记录实体（含预约ID） —— 工厂方法，构建完整的 MedicalRecord 对象。
     *
     * 注意：此方法只构建对象，不执行数据库插入。调用方需自行调用 medicalRecordMapper.insert()。
     *
     * @param patientId          患者ID
     * @param doctorId           医生ID
     * @param appointmentId      关联的预约ID
     * @param diagnosis          诊断结果
     * @param treatmentPlan      治疗方案
     * @param prescriptionContent 处方内容
     * @param admissionId        住院记录ID（可空）
     * @return MedicalRecord 构建好的诊疗记录实体（recordDate 自动设为当前时间，状态等字段由调用方设置）
     */
    public MedicalRecord createMedicalRecord(Long patientId, Long doctorId, Long appointmentId, String diagnosis,
                                              String treatmentPlan, String prescriptionContent,
                                              Long admissionId) {
        MedicalRecord record = new MedicalRecord();
        record.setPatientId(patientId);
        record.setDoctorId(doctorId);
        record.setAppointmentId(appointmentId);
        record.setRecordDate(LocalDateTime.now());
        record.setDiagnosis(diagnosis);
        record.setTreatmentPlan(treatmentPlan);
        record.setPrescriptionContent(prescriptionContent);
        record.setAdmissionId(admissionId);
        return record;
    }

    /**
     * 扣减药品库存 —— 从药品库存中扣除指定数量。
     *
     * @param drugId   药品ID
     * @param quantity 扣减数量
     * @return int 受影响的行数（>0 表示成功，0 表示未找到药品或库存不足）
     */
    public int changeMedicationStock(Long drugId, Integer quantity) {
        return drugMapper.deductStock(drugId, quantity);
    }

    /**
     * 创建订单明细实体 —— 工厂方法，构建 OrderDetail 对象并自动计算小计金额。
     *
     * @param orderId   所属订单ID
     * @param drugId    药品ID（同时作为 medicationId）
     * @param quantity  药品数量
     * @param unitPrice 药品单价
     * @return OrderDetail 构建好的订单明细实体
     */
    public OrderDetail createOrderDetail(Long orderId, Long drugId, Integer quantity, Double unitPrice) {
        OrderDetail detail = new OrderDetail();
        detail.setOrderId(orderId);
        detail.setMedicationId(drugId);
        detail.setQuantity(quantity);
        // 小计 = 单价 × 数量，使用 BigDecimal 保证精度
        detail.setSubtotal(BigDecimal.valueOf(unitPrice).multiply(BigDecimal.valueOf(quantity)));
        return detail;
    }

    /**
     * 将 Object 安全转换为 Long —— 用于处理前端传来的 JSON 数据中的数值字段。
     *
     * 支持两种输入格式：Number（Integer/Long/Double等）或 String 数字。
     *
     * @param value 待转换的 Object（可能为 Number 或 String）
     * @return Long 值，如果 value 为 null 或无法解析则返回 null
     */
    private Long parseLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        String text = value.toString().trim();
        return text.isEmpty() ? null : Long.valueOf(text);
    }

    /**
     * 将 Object 安全转换为 Integer —— 用于处理前端传来的 JSON 数据中的数值字段。
     *
     * @param value 待转换的 Object（可能为 Number 或 String）
     * @return Integer 值，如果 value 为 null 或无法解析则返回 null
     */
    private Integer parseInteger(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.intValue();
        String text = value.toString().trim();
        return text.isEmpty() ? null : Integer.valueOf(text);
    }

    /**
     * 字符串空白判断 —— 工具方法。
     *
     * @param value 待判断的字符串
     * @return true=为空或纯空白，false=有实际内容
     */
    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /**
     * 分配住院护士 —— 根据医生-护士关联关系，为住院记录自动分配负责护士。
     *
     * 业务规则：
     * - 查询该医生负责的所有活跃护士
     * - 为每位护士创建一条 AdmissionNurseRelation 记录
     * - 每条记录的初始状态为"在护"
     *
     * 设计意图：医生和护士之间存在固定的合作关系（doctor_nurse_relation 表），
     *          入院时自动将医生的合作护士分配给该患者，确保护理责任的连贯性。
     *
     * @param admissionId 住院记录ID
     * @param doctorId    主治医生ID
     */
    private void assignAdmissionNurses(Long admissionId, Long doctorId) {
        if (admissionId == null || doctorId == null) return;
        // 查询该医生关联的所有护士ID
        List<Long> nurseIds = doctorNurseRelationMapper.getNurseIdsByDoctorId(doctorId);
        for (Long nurseId : nurseIds) {
            AdmissionNurseRelation relation = new AdmissionNurseRelation();
            relation.setAdmissionId(admissionId);
            relation.setNurseId(nurseId);
            relation.setAssignedAt(LocalDateTime.now());
            relation.setStatus("在护");  // 初始状态：在护理中
            admissionNurseRelationMapper.insert(relation);
        }
    }
}
