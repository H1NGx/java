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
 * 病房 (文档 图42: Ward)
 * 属性: wardId, type, location, totalCapacity, availableBeds, cost
 * 方法: occupyBed, releaseBed, getAvailableWards
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("wards")
public class Ward {
    @TableId(type = IdType.AUTO)
    private Long wardId;

    private String type;

    private String location;

    @TableField("total_capacity")
    private Integer totalCapacity;

    @TableField("available_beds")
    private Integer availableBeds;

    private BigDecimal cost;

    public void occupyBed(Long wardId) {
        if (this.availableBeds != null && this.availableBeds > 0) {
            this.availableBeds--;
        }
    }

    public void releaseBed(Long wardId) {
        if (this.availableBeds != null && this.totalCapacity != null
                && this.availableBeds < this.totalCapacity) {
            this.availableBeds++;
        }
    }

    public List<Ward> getAvailableWards() {
        return List.of();
    }
}
