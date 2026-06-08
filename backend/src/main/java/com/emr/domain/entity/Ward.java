package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 病房实体类
 * <p>
 * 对应数据库表 wards，记录医院各病房的基本信息。
 * 病房有固定的总床位容量，系统通过 availableBeds 跟踪剩余可分配床位。
 * 患者入院时占用一个床位，出院时释放。
 * (文档 图42: Ward)
 * <p>
 * 核心属性: wardId（主键）, type（病房类型）, location（位置）,
 *           totalCapacity（总床位数）, availableBeds（可用床位数）, cost（费用）
 * <p>
 * 业务方法: occupyBed（占用床位）, releaseBed（释放床位）,
 *           getAvailableWards（查询可用病房）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("wards")
public class Ward {

    /**
     * 病房主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long wardId;

    /**
     * 病房类型（如：普通病房、双人间、单人间、ICU）
     */
    private String type;

    /**
     * 病房位置（如：3楼A区301室）
     */
    private String location;

    /**
     * 该病房的总床位容量
     */
    @TableField("total_capacity")
    private Integer totalCapacity;

    /**
     * 当前可用床位数（空闲床位数量）
     */
    @TableField("available_beds")
    private Integer availableBeds;

    /**
     * 床位费用（每天费用）
     */
    private BigDecimal cost;

    /**
     * 占用一个床位
     * <p>
     * 患者入院时调用，将可用床位数减一。
     * 只有当还有可用床位时才执行操作。
     *
     * @param wardId 病房ID
     */
    public void occupyBed(Long wardId) {
        if (this.availableBeds != null && this.availableBeds > 0) {
            this.availableBeds--;
        }
    }

    /**
     * 释放一个床位
     * <p>
     * 患者出院时调用，将可用床位数加一。
     * 只有当可用床位数小于总容量时才执行（防止超出上限）。
     *
     * @param wardId 病房ID
     */
    public void releaseBed(Long wardId) {
        if (this.availableBeds != null && this.totalCapacity != null
                && this.availableBeds < this.totalCapacity) {
            this.availableBeds++;
        }
    }

    /**
     * 查询所有可用病房（当前有空床位的病房）
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     *
     * @return 可用病房列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<Ward> getAvailableWards() {
        return List.of();
    }
}
