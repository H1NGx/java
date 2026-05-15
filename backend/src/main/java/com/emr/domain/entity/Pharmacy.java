package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;

/**
 * 药房 (文档 图41: Pharmacy)
 * 属性: pharmacyId, name, location, contact
 * 方法: getPharmacyList
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("pharmacies")
public class Pharmacy {
    @TableId(type = IdType.AUTO)
    private Long pharmacyId;
    private String name;
    private String location;
    private String contact;

    public List<Pharmacy> getPharmacyList() {
        return List.of();
    }
}
