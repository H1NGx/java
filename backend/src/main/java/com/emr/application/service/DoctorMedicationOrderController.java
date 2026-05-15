package com.emr.application.service;

import com.emr.application.dto.ActionResult;
import com.emr.domain.entity.Drug;
import com.emr.domain.entity.MedicationOrder;
import com.emr.domain.entity.OrderDetail;
import com.emr.infrastructure.mapper.DrugMapper;
import com.emr.infrastructure.mapper.MedicationOrderMapper;
import com.emr.infrastructure.mapper.OrderDetailMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 医生药品订单控制类 (任务书取消药品订单顺序图)
 * 方法: queryAllMedicationOrders, queryMedicationOrderByDoctorId, queryDrugStock,
 *       checkDrugStock, cancelMedicationOrder, getMedicationOrderDetailById,
 *       getMedicationOrderByDoctorIdAndName
 */
@Service
@RequiredArgsConstructor
public class DoctorMedicationOrderController {

    private final MedicationOrderMapper medicationOrderMapper;
    private final OrderDetailMapper orderDetailMapper;
    private final DrugMapper drugMapper;

    @Transactional
    public ActionResult cancelMedicationOrder(Long orderId, Long doctorId) {
        MedicationOrder order = medicationOrderMapper.selectById(orderId);
        if (order == null) return ActionResult.fail("订单不存在");
        if (!order.getDoctorId().equals(doctorId)) return ActionResult.fail("无权取消此订单");
        if (!"待取药".equals(order.getStatus()) || !isWaitingPickup(order.getPickupStatus())) {
            return ActionResult.fail("只有未取药的待取药订单可以取消");
        }

        List<OrderDetail> details = orderDetailMapper.getDetailByOrderId(orderId);
        for (OrderDetail detail : details) {
            queryDrugStock(detail.getMedicationId());
            drugMapper.addStock(detail.getMedicationId(), detail.getQuantity());
        }

        orderDetailMapper.deleteByOrderId(orderId);
        medicationOrderMapper.deleteById(orderId);
        return ActionResult.ok("订单取消成功");
    }

    public List<MedicationOrder> queryAllMedicationOrders(Long doctorId) {
        return medicationOrderMapper.getOrderByDoctorId(doctorId);
    }

    public List<MedicationOrder> queryMedicationOrderByDoctorId(Long doctorId) {
        return medicationOrderMapper.getOrderByDoctorId(doctorId);
    }

    public List<MedicationOrder> getMedicationOrderByDoctorIdAndName(Long doctorId, String patientName) {
        return medicationOrderMapper.getOrderByDoctorIdAndName(doctorId, patientName);
    }

    public MedicationOrder getMedicationOrderDetailById(Long orderId) {
        return medicationOrderMapper.getOrderDetailById(orderId);
    }

    public Integer queryDrugStock(Long drugId) {
        Drug drug = drugMapper.selectById(drugId);
        return drug != null ? drug.getStock() : 0;
    }

    public boolean checkDrugStock(Long drugId, Integer quantity) {
        Drug drug = drugMapper.selectById(drugId);
        return drug != null && drug.getStock() >= quantity;
    }

    private boolean isWaitingPickup(String pickupStatus) {
        return pickupStatus == null || "未取药".equals(pickupStatus) || "待取药".equals(pickupStatus);
    }
}
