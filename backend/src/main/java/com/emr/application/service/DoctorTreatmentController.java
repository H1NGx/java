package com.emr.application.service;

import com.emr.domain.entity.*;
import com.emr.infrastructure.mapper.*;
import com.emr.application.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 医生治疗控制类 (文档 图27 诊断, 图28 开药品订单, 图44)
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
    private final MedicationOrderMapper medicationOrderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final WardMapper wardMapper;
    private final DrugMapper drugMapper;
    private final DoctorMapper doctorMapper;
    private final PatientMapper patientMapper;

    /**
     * 图27: ShowPrescriptionWindow → ConveyInformation → createMedicalRecord → [createAdmissionRecord]
     */
    @Transactional
    public ActionResult prescribeDrug(Long patientId, Long doctorId, Long appointmentId,
                                       String diagnosis, String treatmentPlan,
                                       String prescriptionContent, boolean needAdmission,
                                       Long wardId, String wardType) {
        // 1. Create medical record (图27: createMedicalRecord)
        MedicalRecord record = createMedicalRecord(patientId, doctorId, diagnosis,
                treatmentPlan, prescriptionContent, null);
        medicalRecordMapper.insert(record);

        // 2. If admission needed (图27: createAdmissionRecord)
        if (needAdmission) {
            AdmissionRecord admission = new AdmissionRecord();
            admission.setPatientId(patientId);
            admission.setWardId(wardId);
            admission.setAdmissionDate(LocalDateTime.now());
            admission.setAdmissionReason(diagnosis);
            admission.setStatus("住院中");
            admissionRecordMapper.insert(admission);

            // Update medical record with admission id
            record.setAdmissionId(admission.getAdmissionId());
            medicalRecordMapper.updateById(record);

            // Update bed status (图20: UpdateBedStatus)
            updateBedStatus(wardId, true);
        }

        // 3. Update appointment status
        appointmentMapper.updateStatus(appointmentId, "已完成");

        return ActionResult.ok("诊断提交成功", Map.of("recordId", record.getRecordId()));
    }

    /**
     * 图28: getMedicalRecordByPatientId → ShowPrescriptionWindow → ConveyInformation
     *       → checkDrugStock → createMedicationOrder → createOrderDetail → updateDrugStock
     */
    @Transactional
    public ActionResult createMedicationOrder(Long patientId, Long doctorId, Long pharmacyId,
                                               Long departmentId, List<Map<String, Object>> drugItems) {
        // 1. Check drug stock (图28: checkDrugStock)
        for (Map<String, Object> item : drugItems) {
            Long drugId = Long.valueOf(item.get("drugId").toString());
            Integer quantity = Integer.valueOf(item.get("quantity").toString());
            Drug drug = drugMapper.selectById(drugId);
            if (drug == null) return ActionResult.fail("药品不存在: " + drugId);
            if (drug.getStock() < quantity) return ActionResult.fail("药品库存不足: " + drug.getName());
        }

        // 2. Create medication order (图28: createMedicationOrder)
        MedicationOrder order = new MedicationOrder();
        order.setPatientId(patientId);
        order.setDoctorId(doctorId);
        order.setPharmacyId(pharmacyId);
        order.setDepartmentId(departmentId);
        order.setOrderDate(LocalDateTime.now());
        order.setTotalPrice(0.0);
        order.setStatus("待取药");
        order.setPickupStatus("未取药");
        medicationOrderMapper.insert(order);

        // 3. Create order details & update drug stock (图28: createOrderDetail + updateDrugStock)
        double totalPrice = 0.0;
        for (Map<String, Object> item : drugItems) {
            Long drugId = Long.valueOf(item.get("drugId").toString());
            Integer quantity = Integer.valueOf(item.get("quantity").toString());
            Drug drug = drugMapper.selectById(drugId);

            OrderDetail detail = new OrderDetail();
            detail.setOrderId(order.getOrderId());
            detail.setMedicationId(drugId);
            detail.setQuantity(quantity);
            detail.setSubtotal(drug.getPrice().multiply(java.math.BigDecimal.valueOf(quantity)));
            orderDetailMapper.insert(detail);

            totalPrice += drug.getPrice().doubleValue() * quantity;
            changeMedicationStock(drugId, quantity); // deduct stock
        }

        // Update total price
        order.setTotalPrice(totalPrice);
        medicationOrderMapper.updateById(order);

        return ActionResult.ok("药品订单创建成功", Map.of("orderId", order.getOrderId()));
    }

    // === 文档规定的独立方法 (图44 边界类图) ===

    /**
     * 图20: UpdateAdmissionRecord(admissionRecordId, dischargeDate, status="已出院")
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
     * 图20: UpdateBedStatus(wardId, availableBeds + 1)
     */
    public void updateBedStatus(Long wardId, boolean release) {
        if (release) {
            wardMapper.releaseBed(wardId);
        } else {
            wardMapper.occupyBed(wardId);
        }
    }

    /**
     * 图28: checkDrugStock(drugId, quantity)
     */
    public boolean checkMedicationStock(Long drugId, Integer quantity) {
        Drug drug = drugMapper.selectById(drugId);
        return drug != null && drug.getStock() >= quantity;
    }

    /**
     * 图27: createMedicalRecord(patientId, appointmentId, diagnosis, treatmentPlan, prescriptionContent)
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
     * 图28: changeMedicationStock (updateDrugStock)
     */
    public void changeMedicationStock(Long drugId, Integer quantity) {
        drugMapper.deductStock(drugId, quantity);
    }

    /**
     * 图28: createOrderDetail(orderId, drugId, quantity, unitPrice)
     */
    public OrderDetail createOrderDetail(Long orderId, Long drugId, Integer quantity, Double unitPrice) {
        OrderDetail detail = new OrderDetail();
        detail.setOrderId(orderId);
        detail.setMedicationId(drugId);
        detail.setQuantity(quantity);
        detail.setSubtotal(java.math.BigDecimal.valueOf(unitPrice * quantity));
        return detail;
    }
}
