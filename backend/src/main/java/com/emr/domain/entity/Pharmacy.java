package com.emr.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;

/**
 * 药房实体类
 * <p>
 * 对应数据库表 pharmacies，记录医院药房的基本信息。
 * 药房是药品发放的执行机构，医生的处方单最终由指定药房完成发药。
 * (文档 图41: Pharmacy)
 * <p>
 * 核心属性: pharmacyId（主键）, name（药房名称）, location（位置）, contact（联系电话）
 * <p>
 * 业务方法: getPharmacyList（获取药房列表）
 *
 * @author EMR Team
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("pharmacies")
public class Pharmacy {

    /**
     * 药房主键ID，自增
     */
    @TableId(type = IdType.AUTO)
    private Long pharmacyId;

    /**
     * 药房名称
     */
    private String name;

    /**
     * 药房位置（如：门诊楼1楼大厅左侧）
     */
    private String location;

    /**
     * 药房联系电话
     */
    private String contact;

    /**
     * 获取药房列表
     * <p>
     * 领域方法，实际查询逻辑由 Service 层完成。
     * 用于医生开处方时选择发药药房。
     *
     * @return 药房列表（领域层返回空列表，业务逻辑在 Service 中实现）
     */
    public List<Pharmacy> getPharmacyList() {
        return List.of();
    }
}
