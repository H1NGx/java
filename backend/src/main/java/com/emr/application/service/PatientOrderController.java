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
 * 患者订单控制类 —— 应用层服务，为患者端提供药品订单的查询和取药确认功能。
 *
 * 在系统架构中的角色：
 * - 属于 application 层（应用服务层），服务于患者端的"我的订单"界面
 * - 负责药品订单的查询（全部/按日期/详情）和取药确认
 * - 取药确认是整个就诊流程中患者的最后一个操作节点
 *
 * 核心业务能力：
 * - updateStatus：确认取药，完成订单状态的最终流转
 * - getMedicationOrderByPatientId：查询患者的全部药品订单
 * - getMedicationOrderByIdAndDate：查询患者的全部订单（当前实现与前者相同）
 * - getMedicationOrderDetailById：查询订单详情（含药品明细）
 *
 * 涉及文档：任务书确认取药顺序图
 *
 * 主要方法: updateStatus（确认取药）、getMedicationOrderByPatientId（按患者查询订单）、
 *           getMedicationOrderByIdAndDate（按患者查询订单）、
 *           getMedicationOrderDetailById（订单详情）
 */
@Service
@RequiredArgsConstructor
public class PatientOrderController {

    /** 药品订单数据访问 */
    private final MedicationOrderMapper medicationOrderMapper;
    /** 订单明细数据访问（当前未直接使用，保留用于后续扩展） */
    @SuppressWarnings("unused")
    private final OrderDetailMapper orderDetailMapper;

    /**
     * 确认取药 —— 患者在药房取药后点击确认，完成订单。
     *
     * 业务场景：患者到达药房，出示订单，药师发药后患者在系统中确认已取药。
     *          此操作标志着一个药品订单的完整生命周期结束。
     *
     * 业务流程：
     * 1. 根据 orderId 查找订单
     * 2. 权限校验：只有该订单所属的患者本人可以确认取药
     * 3. 状态校验：
     *    a. 已完成/已取药的订单不可重复确认
     *    b. 只有"待取药"状态的订单可以确认取药
     * 4. 同时更新订单状态为"已完成"和取药状态为"已取药"
     *
     * @param orderId   药品订单ID
     * @param status    目标状态（预留参数，当前流程中固定为"已完成"）
     * @param patientId 患者ID（用于权限校验）
     * @return ActionResult
     *         - 成功："取药确认成功"
     *         - 失败：订单不存在、无权操作、订单已完成、非待取药状态等
     *
     * 事务说明：@Transactional 确保取药确认的原子性
     *
     * 关键决策点：
     * - 订单状态和取药状态同步更新为"已完成"/"已取药"，防止数据不一致
     * - "已完成"和"已取药"状态不可逆，防止重复取药
     * - 只有订单所属患者本人可操作，防止他人冒领
     */
    @Transactional
    public ActionResult updateStatus(Long orderId, String status, Long patientId) {
        // 第一步：查找订单
        MedicationOrder order = medicationOrderMapper.selectById(orderId);
        if (order == null) return ActionResult.fail("订单不存在");
        // 第二步：权限校验
        if (!order.getPatientId().equals(patientId)) return ActionResult.fail("无权操作此订单");
        // 第三步：状态校验 —— 已完成/已取药的订单不可重复确认
        if ("已完成".equals(order.getStatus()) || "已取药".equals(order.getPickupStatus())) {
            return ActionResult.fail("订单已完成，无需重复确认");
        }
        // 只有"待取药"状态可以确认取药
        if (!"待取药".equals(order.getStatus())) {
            return ActionResult.fail("只有待取药订单可以确认取药");
        }

        // 第四步：更新订单状态和取药状态（同步更新，原子操作）
        medicationOrderMapper.updateOrderAndPickupStatus(orderId, "已完成", "已取药");
        return ActionResult.ok("取药确认成功");
    }

    /**
     * 按患者ID查询药品订单列表 —— 获取该患者的所有药品订单。
     *
     * @param patientId 患者ID
     * @return List<MedicationOrder> 该患者的全部药品订单列表
     */
    public List<MedicationOrder> getMedicationOrderByPatientId(Long patientId) {
        return medicationOrderMapper.getOrderByPatientId(patientId);
    }

    /**
     * 按患者ID和日期范围查询药品订单 —— 当前实现为查询全部订单。
     *
     * 方法签名预留了日期过滤参数（startDate、endDate），便于后续增强按日期筛选的功能。
     * 当前在 Mapper 层尚未实现日期过滤逻辑，因此等价于 getMedicationOrderByPatientId。
     *
     * @param patientId 患者ID
     * @param startDate 起始日期（预留参数，当前未使用）
     * @param endDate   终止日期（预留参数，当前未使用）
     * @return List<MedicationOrder> 该患者的全部药品订单列表
     */
    public List<MedicationOrder> getMedicationOrderByIdAndDate(Long patientId, String startDate, String endDate) {
        return medicationOrderMapper.getOrderByPatientId(patientId);
    }

    /**
     * 查询药品订单详情（含明细） —— 获取某条订单的完整信息及其药品明细列表。
     *
     * 业务场景：患者点击订单列表中的某条记录，查看订单中每种药品的名称、数量、价格等。
     *
     * @param orderId 订单ID
     * @return MedicationOrder 订单详情实体（包含订单明细列表）
     */
    public MedicationOrder getMedicationOrderDetailById(Long orderId) {
        return medicationOrderMapper.getOrderDetailById(orderId);
    }
}
