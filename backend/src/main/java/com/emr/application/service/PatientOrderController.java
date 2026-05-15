package com.emr.application.service;

import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.MedicationOrder;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 病人订单控制类 (任务书确认取药顺序图)
 * 方法: updateStatus, getMedicationOrderByPatientId,
 *       getMedicationOrderByIdAndDate, getMedicationOrderDetailById
 */
@Service
@RequiredArgsConstructor
public class PatientOrderController {

    private final MedicationOrderMapper medicationOrderMapper;
    @SuppressWarnings("unused")
    private final OrderDetailMapper orderDetailMapper;

    @Transactional
    public ActionResult updateStatus(Long orderId, String status, Long patientId) {
        MedicationOrder order = medicationOrderMapper.selectById(orderId);
        if (order == null) return ActionResult.fail("订单不存在");
        if (!order.getPatientId().equals(patientId)) return ActionResult.fail("无权操作此订单");
        if ("已完成".equals(order.getStatus()) || "已取药".equals(order.getPickupStatus())) {
            return ActionResult.fail("订单已完成，无需重复确认");
        }
        if (!"待取药".equals(order.getStatus())) {
            return ActionResult.fail("只有待取药订单可以确认取药");
        }

        medicationOrderMapper.updateOrderAndPickupStatus(orderId, "已完成", "已取药");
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
