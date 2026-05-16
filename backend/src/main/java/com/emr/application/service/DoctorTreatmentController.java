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
 * 医生治疗控制类 (任务书诊断/开药品订单/住院与出院相关顺序图)
 * 方法: updateAdmissionRecord, updateBedStatus, createMedicationOrder,
 *       checkMedicationStock, createMedicalRecord, changeMedicationStock,
 *       createOrderDetail, prescribeDrug
 */
@Service
@RequiredArgsConstructor
public class DoctorTreatmentController {

    private final AppointmentMapper appointmentMapper;
    private final MedicalRecordMapper medicalRecordMapper;
    private final AdmissionRecordMapper admissionRecordMapper;
    private final AdmissionNurseRelationMapper admissionNurseRelationMapper;
    private final MedicationOrderMapper medicationOrderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final WardMapper wardMapper;
    private final DrugMapper drugMapper;
    private final DoctorMapper doctorMapper;
    private final DoctorNurseRelationMapper doctorNurseRelationMapper;
    private final PatientMapper patientMapper;

    @Transactional
    public ActionResult prescribeDrug(Long patientId, Long doctorId, Long appointmentId,
                                       String diagnosis, String treatmentPlan,
                                       String prescriptionContent, boolean needAdmission,
                                       Long wardId, String wardType) {
        if (patientId == null || doctorId == null || appointmentId == null) {
            return ActionResult.fail("诊疗信息不完整");
        }
        Patient patient = patientMapper.selectById(patientId);
        if (patient == null) return ActionResult.fail("患者不存在");
        Doctor doctor = doctorMapper.selectById(doctorId);
        if (doctor == null) return ActionResult.fail("医生不存在");
        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) return ActionResult.fail("预约不存在");
        if (!doctorId.equals(appointment.getDoctorId()) || !patientId.equals(appointment.getPatientId())) {
            return ActionResult.fail("预约信息与当前医生/患者不匹配");
        }
        if ("已取消".equals(appointment.getStatus())) {
            return ActionResult.fail("已取消的预约不能开具诊疗记录");
        }
        if (!"就诊中".equals(appointment.getStatus())) {
            return ActionResult.fail("请先由护士完成签到并开始就诊");
        }
        if (medicalRecordMapper.getRecordByAppointmentId(appointmentId) != null) {
            return ActionResult.fail("该预约已开具诊疗记录");
        }
        if (isBlank(diagnosis)) return ActionResult.fail("诊断结果不能为空");

        Long admissionId = null;
        if (needAdmission) {
            if (wardId == null) return ActionResult.fail("请选择病房");
            Ward ward = wardMapper.selectById(wardId);
            if (ward == null) return ActionResult.fail("病房不存在");
            if (ward.getAvailableBeds() == null || ward.getAvailableBeds() <= 0) {
                return ActionResult.fail("所选病房暂无可用床位");
            }

            AdmissionRecord admission = new AdmissionRecord();
            admission.setPatientId(patientId);
            admission.setWardId(wardId);
            admission.setAppointmentId(appointmentId);
            admission.setAdmissionDate(LocalDateTime.now());
            admission.setAdmissionReason(diagnosis);
            admission.setStatus("住院中");
            admissionRecordMapper.insert(admission);
            admissionId = admission.getAdmissionId();
            assignAdmissionNurses(admissionId, doctorId);
            updateBedStatus(wardId, false);
        }

        MedicalRecord record = createMedicalRecord(patientId, doctorId, appointmentId, diagnosis,
                treatmentPlan, prescriptionContent, admissionId);
        record.setStatus(needAdmission ? "住院中" : "就诊中");
        record.setEndAt(null);
        medicalRecordMapper.insert(record);

        appointmentMapper.updateStatus(appointmentId, needAdmission ? "住院中" : "就诊中");

        return ActionResult.ok("诊断提交成功", Map.of("recordId", record.getRecordId()));
    }

    @Transactional
    public ActionResult createMedicationOrder(Long patientId, Long doctorId, Long pharmacyId,
                                               Long departmentId, List<Map<String, Object>> drugItems) {
        return createMedicationOrder(patientId, doctorId, pharmacyId, departmentId, null, null, drugItems);
    }

    @Transactional
    public ActionResult createMedicationOrder(Long patientId, Long doctorId, Long pharmacyId,
                                               Long departmentId, Long appointmentId, Long medicalRecordId,
                                               List<Map<String, Object>> drugItems) {
        if (patientId == null || doctorId == null || pharmacyId == null) {
            return ActionResult.fail("药品订单信息不完整");
        }
        if (drugItems == null || drugItems.isEmpty()) {
            return ActionResult.fail("请至少选择一种药品");
        }
        Patient patient = patientMapper.selectById(patientId);
        if (patient == null) return ActionResult.fail("患者不存在");
        Doctor doctor = doctorMapper.selectById(doctorId);
        if (doctor == null) return ActionResult.fail("医生不存在");
        if (departmentId == null) departmentId = doctor.getDepartmentId();

        MedicalRecord appointmentRecord = null;
        if (appointmentId != null) {
            Appointment appointment = appointmentMapper.selectById(appointmentId);
            if (appointment == null) return ActionResult.fail("预约不存在");
            if (!doctorId.equals(appointment.getDoctorId()) || !patientId.equals(appointment.getPatientId())) {
                return ActionResult.fail("药品订单与预约信息不匹配");
            }
            if (!"就诊中".equals(appointment.getStatus()) && !"住院中".equals(appointment.getStatus())) {
                return ActionResult.fail("只有就诊中或住院中的患者可以创建药品订单");
            }
            appointmentRecord = medicalRecordMapper.getRecordByAppointmentId(appointmentId);
            if (appointmentRecord == null) {
                return ActionResult.fail("请先写处方或诊疗记录，再创建药品订单");
            }
        }

        if (medicalRecordId == null && appointmentRecord != null) {
            medicalRecordId = appointmentRecord.getRecordId();
        }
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
        if (medicalRecordId == null) {
            MedicalRecord latestRecord = medicalRecordMapper.getLatestRecordByPatientAndDoctor(patientId, doctorId);
            if (latestRecord != null) {
                medicalRecordId = latestRecord.getRecordId();
                if (appointmentId == null) appointmentId = latestRecord.getAppointmentId();
            }
        }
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
        if (medicalRecordId == null) {
            MedicalRecord record = createMedicalRecord(patientId, doctorId, appointmentId,
                    "药品订单", null, "药品订单", null);
            record.setStatus("已完成");
            record.setEndAt(LocalDateTime.now());
            medicalRecordMapper.insert(record);
            medicalRecordId = record.getRecordId();
        }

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

        MedicationOrder order = new MedicationOrder();
        order.setPatientId(patientId);
        order.setDoctorId(doctorId);
        order.setPharmacyId(pharmacyId);
        order.setDepartmentId(departmentId);
        order.setAppointmentId(appointmentId);
        order.setMedicalRecordId(medicalRecordId);
        order.setOrderDate(LocalDateTime.now());
        order.setOrderPrice(0.0);
        order.setTotalPrice(0.0);
        order.setStatus("待取药");
        order.setPickupStatus("未取药");
        medicationOrderMapper.insert(order);

        BigDecimal totalPrice = BigDecimal.ZERO;
        for (Map<String, Object> item : drugItems) {
            Long drugId = parseLong(item.get("drugId"));
            Integer quantity = parseInteger(item.get("quantity"));
            Drug drug = drugMapper.selectById(drugId);
            BigDecimal subtotal = drug.getPrice().multiply(BigDecimal.valueOf(quantity));

            OrderDetail detail = createOrderDetail(order.getOrderId(), drugId, quantity, drug.getPrice().doubleValue());
            detail.setSubtotal(subtotal);
            orderDetailMapper.insert(detail);

            int changed = changeMedicationStock(drugId, quantity);
            if (changed <= 0) {
                throw new IllegalStateException("药品库存扣减失败: " + drug.getName());
            }
            totalPrice = totalPrice.add(subtotal);
        }

        order.setOrderPrice(totalPrice.doubleValue());
        order.setTotalPrice(totalPrice.doubleValue());
        medicationOrderMapper.updateById(order);

        return ActionResult.ok("药品订单创建成功", Map.of("orderId", order.getOrderId()));
    }

    @Transactional
    public ActionResult createMedicationOrder(Long patientId, Long doctorId, Long pharmacyId,
                                               Long departmentId, Long appointmentId, Long medicalRecordId,
                                               String diagnosis, String treatmentPlan, String prescriptionContent,
                                               List<Map<String, Object>> drugItems) {
        if (patientId == null || doctorId == null || pharmacyId == null) {
            return ActionResult.fail("药品订单信息不完整");
        }
        Patient patient = patientMapper.selectById(patientId);
        if (patient == null) return ActionResult.fail("患者不存在");
        Doctor doctor = doctorMapper.selectById(doctorId);
        if (doctor == null) return ActionResult.fail("医生不存在");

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

        if (medicalRecordId != null) {
            record = medicalRecordMapper.selectById(medicalRecordId);
            if (record == null) return ActionResult.fail("诊疗记录不存在");
            if (!doctorId.equals(record.getDoctorId()) || !patientId.equals(record.getPatientId())) {
                return ActionResult.fail("药品订单与诊疗记录不匹配");
            }
        }

        if (record == null && appointmentId == null) {
            MedicalRecord latest = medicalRecordMapper.getLatestRecordByPatientAndDoctor(patientId, doctorId);
            if (latest != null && ("就诊中".equals(latest.getStatus()) || "住院中".equals(latest.getStatus()))) {
                record = latest;
                appointmentId = latest.getAppointmentId();
            }
        }

        if (record == null) {
            if (isBlank(diagnosis)) return ActionResult.fail("开药前请填写诊断");
            if (isBlank(treatmentPlan)) return ActionResult.fail("开药前请填写医嘱或治疗方案");
            record = createMedicalRecord(patientId, doctorId, appointmentId,
                    diagnosis.trim(), treatmentPlan.trim(), normalizePrescriptionContent(prescriptionContent), null);
            record.setStatus(appointment == null ? "就诊中" : appointment.getStatus());
            record.setEndAt(null);
            medicalRecordMapper.insert(record);
        } else {
            if (!"就诊中".equals(record.getStatus()) && !"住院中".equals(record.getStatus())) {
                return ActionResult.fail("已完成或已出院的诊疗记录不能再创建药品订单");
            }
            updateRecordAdvice(record, diagnosis, treatmentPlan, prescriptionContent);
        }

        return createMedicationOrder(patientId, doctorId, pharmacyId, departmentId,
                appointmentId, record.getRecordId(), drugItems);
    }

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

    private String normalizePrescriptionContent(String prescriptionContent) {
        return isBlank(prescriptionContent) ? "药品订单用药" : prescriptionContent.trim();
    }

    public AdmissionRecord updateAdmissionRecord(Long admissionRecordId, LocalDateTime dischargeDate, String status) {
        AdmissionRecord record = admissionRecordMapper.selectById(admissionRecordId);
        if (record != null) {
            record.setDischargeDate(dischargeDate);
            record.setStatus(status);
            admissionRecordMapper.updateById(record);
        }
        return record;
    }

    public void updateBedStatus(Long wardId, boolean release) {
        if (wardId == null) return;
        if (release) {
            wardMapper.releaseBed(wardId);
        } else {
            wardMapper.occupyBed(wardId);
        }
    }

    public boolean checkMedicationStock(Long drugId, Integer quantity) {
        Drug drug = drugMapper.selectById(drugId);
        return drug != null && drug.getStock() != null && drug.getStock() >= quantity;
    }

    public MedicalRecord createMedicalRecord(Long patientId, Long doctorId, String diagnosis,
                                              String treatmentPlan, String prescriptionContent,
                                              Long admissionId) {
        return createMedicalRecord(patientId, doctorId, null, diagnosis, treatmentPlan, prescriptionContent, admissionId);
    }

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

    public int changeMedicationStock(Long drugId, Integer quantity) {
        return drugMapper.deductStock(drugId, quantity);
    }

    public OrderDetail createOrderDetail(Long orderId, Long drugId, Integer quantity, Double unitPrice) {
        OrderDetail detail = new OrderDetail();
        detail.setOrderId(orderId);
        detail.setMedicationId(drugId);
        detail.setQuantity(quantity);
        detail.setSubtotal(BigDecimal.valueOf(unitPrice).multiply(BigDecimal.valueOf(quantity)));
        return detail;
    }

    private Long parseLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        String text = value.toString().trim();
        return text.isEmpty() ? null : Long.valueOf(text);
    }

    private Integer parseInteger(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.intValue();
        String text = value.toString().trim();
        return text.isEmpty() ? null : Integer.valueOf(text);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void assignAdmissionNurses(Long admissionId, Long doctorId) {
        if (admissionId == null || doctorId == null) return;
        List<Long> nurseIds = doctorNurseRelationMapper.getNurseIdsByDoctorId(doctorId);
        for (Long nurseId : nurseIds) {
            AdmissionNurseRelation relation = new AdmissionNurseRelation();
            relation.setAdmissionId(admissionId);
            relation.setNurseId(nurseId);
            relation.setAssignedAt(LocalDateTime.now());
            relation.setStatus("在护");
            admissionNurseRelationMapper.insert(relation);
        }
    }
}
