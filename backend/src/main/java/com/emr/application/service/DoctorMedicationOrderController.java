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
 * 医生药品订单控制类 —— 应用层服务，为医生端提供药品订单的查询、取消和库存检查功能。
 *
 * 在系统架构中的角色：
 * - 属于 application 层（应用服务层），服务于医生端的药品订单管理界面
 * - 负责药品订单的查询（全部/按姓名）和取消业务流程
 * - 协调药品库存的查询和回退操作
 *
 * 核心业务能力：
 * - cancelMedicationOrder：取消药品订单并回退库存
 * - queryAllMedicationOrders / queryMedicationOrderByDoctorId：按医生查询订单
 * - getMedicationOrderByDoctorIdAndName：按医生+患者姓名组合查询
 * - getMedicationOrderDetailById：查询订单详情（含明细）
 * - queryDrugStock / checkDrugStock：药品库存查询
 *
 * 涉及文档：任务书取消药品订单顺序图
 *
 * 主要方法: cancelMedicationOrder（取消订单）、queryAllMedicationOrders（查询全部）、
 *           queryDrugStock（库存查询）、checkDrugStock（库存充足性检查）
 */
@Service
@RequiredArgsConstructor
public class DoctorMedicationOrderController {

    /** 药品订单数据访问 */
    private final MedicationOrderMapper medicationOrderMapper;
    /** 订单明细数据访问 */
    private final OrderDetailMapper orderDetailMapper;
    /** 药品数据访问 */
    private final DrugMapper drugMapper;

    /**
     * 取消药品订单 —— 医生取消自己开具的药品订单，同时回退药品库存。
     *
     * 业务场景：医生开出药品订单后，在患者尚未取药前因故需要取消订单。
     *
     * 业务流程：
     * 1. 根据 orderId 查找订单
     * 2. 权限校验：只有开单医生本人可以取消
     * 3. 状态校验：只有"待取药"且"未取药"的订单可以取消
     * 4. 遍历订单明细，逐条将药品库存加回（回退库存）
     * 5. 删除订单明细记录
     * 6. 删除订单主记录
     *
     * @param orderId  药品订单ID
     * @param doctorId 操作医生ID（用于权限校验）
     * @return ActionResult
     *         - 成功："订单取消成功"
     *         - 失败：具体原因（订单不存在、无权操作、状态不允许等）
     *
     * 事务说明：@Transactional 确保库存回退和记录删除的原子性，
     *          任一操作失败则整体回滚，防止库存数据不一致。
     *
     * 关键决策点：
     * - 已取药的订单不可取消（药品已离开药房，无法回退）
     * - 取消时需要先将库存加回再删除订单，否则库存永久丢失
     * - 物理删除订单和明细（而非软删除），因为取消后该订单不应再被引用
     */
    @Transactional
    public ActionResult cancelMedicationOrder(Long orderId, Long doctorId) {
        // 第一步：查找订单
        MedicationOrder order = medicationOrderMapper.selectById(orderId);
        if (order == null) return ActionResult.fail("订单不存在");
        // 第二步：权限校验 —— 只有开单医生可以取消
        if (!order.getDoctorId().equals(doctorId)) return ActionResult.fail("无权取消此订单");
        // 第三步：状态校验 —— 必须是待取药且未取药
        if (!"待取药".equals(order.getStatus()) || !isWaitingPickup(order.getPickupStatus())) {
            return ActionResult.fail("只有未取药的待取药订单可以取消");
        }

        // 第四步：遍历明细，回退库存
        List<OrderDetail> details = orderDetailMapper.getDetailByOrderId(orderId);
        for (OrderDetail detail : details) {
            // 先查询药品（确保药品仍然存在），再将对应数量加回库存
            queryDrugStock(detail.getMedicationId());
            drugMapper.addStock(detail.getMedicationId(), detail.getQuantity());
        }

        // 第五步：删除订单明细
        orderDetailMapper.deleteByOrderId(orderId);
        // 第六步：删除订单主记录
        medicationOrderMapper.deleteById(orderId);
        return ActionResult.ok("订单取消成功");
    }

    /**
     * 查询医生的全部药品订单 —— 获取某位医生开过的所有药品订单。
     *
     * @param doctorId 医生ID
     * @return List<MedicationOrder> 该医生的全部药品订单列表
     */
    public List<MedicationOrder> queryAllMedicationOrders(Long doctorId) {
        return medicationOrderMapper.getOrderByDoctorId(doctorId);
    }

    /**
     * 按医生ID查询药品订单 —— 同 queryAllMedicationOrders，提供语义更明确的方法名。
     *
     * @param doctorId 医生ID
     * @return List<MedicationOrder> 该医生的全部药品订单列表
     */
    public List<MedicationOrder> queryMedicationOrderByDoctorId(Long doctorId) {
        return medicationOrderMapper.getOrderByDoctorId(doctorId);
    }

    /**
     * 按医生ID和患者姓名查询药品订单 —— 支持按患者姓名筛选订单。
     *
     * 业务场景：医生在订单列表中搜索某位患者的药品订单。
     *
     * @param doctorId    医生ID
     * @param patientName 患者姓名（支持模糊匹配）
     * @return List<MedicationOrder> 匹配的药品订单列表
     */
    public List<MedicationOrder> getMedicationOrderByDoctorIdAndName(Long doctorId, String patientName) {
        return medicationOrderMapper.getOrderByDoctorIdAndName(doctorId, patientName);
    }

    /**
     * 查询药品订单详情（含明细） —— 获取某条订单的完整信息及其明细列表。
     *
     * @param orderId 订单ID
     * @return MedicationOrder 订单详情实体（包含订单明细列表）
     */
    public MedicationOrder getMedicationOrderDetailById(Long orderId) {
        return medicationOrderMapper.getOrderDetailById(orderId);
    }

    /**
     * 查询药品库存量 —— 获取某个药品的当前库存数量。
     *
     * @param drugId 药品ID
     * @return Integer 当前库存数量，药品不存在时返回 0
     */
    public Integer queryDrugStock(Long drugId) {
        Drug drug = drugMapper.selectById(drugId);
        return drug != null ? drug.getStock() : 0;
    }

    /**
     * 检查药品库存是否充足 —— 判断某个药品的库存是否满足指定数量需求。
     *
     * @param drugId   药品ID
     * @param quantity 需求数量
     * @return true=库存充足，false=库存不足或药品不存在
     */
    public boolean checkDrugStock(Long drugId, Integer quantity) {
        Drug drug = drugMapper.selectById(drugId);
        return drug != null && drug.getStock() >= quantity;
    }

    /**
     * 判断取药状态是否为"未取药" —— 用于取消订单时的前置状态校验。
     *
     * 只要能证明患者尚未取药（null、未取药、待取药），即可认为订单尚未被领取，
     * 允许医生取消。
     *
     * @param pickupStatus 取药状态字符串
     * @return true=尚未取药（允许取消），false=已取药（不可取消）
     */
    private boolean isWaitingPickup(String pickupStatus) {
        return pickupStatus == null || "未取药".equals(pickupStatus) || "待取药".equals(pickupStatus);
    }
}
