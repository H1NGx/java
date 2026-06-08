package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 药品实体类
 * <p>
 * 对应数据库表 medications，记录医院药房中的药品信息。
 * 药品是处方系统的核心数据，医生开处方时从药品列表中选择，
 * 系统根据库存判断是否可以发药，发药后自动扣减库存。
 * (文档 图41: Drug)
 * <p>
 * 核心属性: medicationId（主键）, name（药品名称）, price（单价）,
 *           stock（库存数量）, specification（规格说明）
 * <p>
 * 业务方法: deductStock（扣减库存）, getDrugList（获取药品列表）,
 *           queryDrugStock（查询药品库存）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("medications")
public class Drug {

    /**
     * 药品主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long medicationId;

    /**
     * 药品名称
     */
    private String name;

    /**
     * 药品单价（元）
     */
    private BigDecimal price;

    /**
     * 库存数量
     */
    private Integer stock;

    /**
     * 药品规格说明（如：10mg/片、100ml/瓶）
     */
    private String specification;

    /**
     * 扣减药品库存
     * <p>
     * 患者取药时调用，从当前库存中减去指定数量。
     * 只有当库存足够时才执行扣减操作。
     *
     * @param drugId   药品ID
     * @param quantity 需要扣减的数量
     */
    public void deductStock(Long drugId, Integer quantity) {
        if (this.stock != null && this.stock >= quantity) {
            this.stock -= quantity;
        }
    }

    /**
     * 获取药品列表
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @return 药品列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<Drug> getDrugList() {
        return List.of();
    }

    /**
     * 查询药品库存
     * <p>
     * 查询指定药品的当前库存数量。
     *
     * @param drugId 药品ID
     * @return 当前库存数量
     */
    public Integer queryDrugStock(Long drugId) {
        return this.stock;
    }
}
