package com.emr.application.service;

import com.emr.domain.entity.*;
import com.emr.infrastructure.mapper.*;
import com.emr.application.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 医生药品订单控制类 (文档 图29 取消药品订单, 图44)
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

    /**
     * 图29: PassFilterCriteria → queryAllMedicationOrders → TransmitCancellationRequest
     *       → getOrderById → getMedicationOrderDetailById → queryDrugStock → addStock
     *       → deleteByOrderId → deleteOrder
     */
    @Transactional
    public ActionResult cancelMedicationOrder(Long orderId, Long doctorId) {
        // 1. getOrderById (图29)
        MedicationOrder order = medicationOrderMapper.selectById(orderId);
        if (order == null) return ActionResult.fail("订单不存在");
        if (!order.getDoctorId().equals(doctorId)) return ActionResult.fail("无权取消此订单");
        if ("已完成".equals(order.getStatus())) return ActionResult.fail("该订单已完成，无法取消");

        // 2. getMedicationOrderDetailById → queryDrugStock → addStock (图29)
        List<OrderDetail> details = orderDetailMapper.getDetailByOrderId(orderId);
        for (OrderDetail detail : details) {
            queryDrugStock(detail.getMedicationId());
            drugMapper.addStock(detail.getMedicationId(), detail.getQuantity());
        }

        // 3. deleteByOrderId + deleteOrder (图29)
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
}
