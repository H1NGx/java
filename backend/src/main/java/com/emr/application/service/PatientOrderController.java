package com.emr.application.service;

import com.emr.domain.entity.*;
import com.emr.infrastructure.mapper.*;
import com.emr.application.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 病人订单控制类 (文档 图30 确认取药, 图43)
 * 方法: updateStatus, getMedicationOrderByPatientId,
 *       getMedicationOrderByIdAndDate, getMedicationOrderDetailById
 */
@Service
@RequiredArgsConstructor
public class PatientOrderController {

    private final MedicationOrderMapper medicationOrderMapper;
    private final OrderDetailMapper orderDetailMapper;

    /**
     * 图30: SubmitRequest(orderId, patientId) → updateStatus(orderId, "已完成")
     */
    @Transactional
    public ActionResult updateStatus(Long orderId, String status, Long patientId) {
        MedicationOrder order = medicationOrderMapper.selectById(orderId);
        if (order == null) return ActionResult.fail("订单不存在");
        if (!order.getPatientId().equals(patientId)) return ActionResult.fail("无权操作此订单");
        if ("已完成".equals(order.getStatus())) return ActionResult.fail("订单已完成，无需重复确认");

        order.setStatus(status);
        order.setPickupStatus("已取药");
        medicationOrderMapper.updateById(order);
        return ActionResult.ok("取药确认成功");
    }

    public List<MedicationOrder> getMedicationOrderByPatientId(Long patientId) {
        return medicationOrderMapper.getOrderByPatientId(patientId);
    }

    public List<MedicationOrder> getMedicationOrderByIdAndDate(Long patientId, String startDate, String endDate) {
        return medicationOrderMapper.getOrderByPatientId(patientId);
    }

    public MedicationOrder getMedicationOrderDetailById(Long orderId) {
        return medicationOrderMapper.getOrderDetailById(orderId);
    }
}
