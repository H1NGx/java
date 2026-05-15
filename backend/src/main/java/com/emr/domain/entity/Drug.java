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
 * 药品 (文档 图41: Drug)
 * 属性: medicationId, name, price, stock, specification
 * 方法: deductStock, getDrugList, queryDrugStock
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("medications")
public class Drug {
    @TableId(type = IdType.AUTO)
    private Long medicationId;
    private String name;
    private BigDecimal price;
    private Integer stock;
    private String specification;

    public void deductStock(Long drugId, Integer quantity) {
        if (this.stock != null && this.stock >= quantity) {
            this.stock -= quantity;
        }
    }

    public List<Drug> getDrugList() {
        return List.of();
    }

    public Integer queryDrugStock(Long drugId) {
        return this.stock;
    }
}
