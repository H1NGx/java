package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Pharmacy;
import org.apache.ibatis.annotations.Mapper;

/**
 * 药房信息 Mapper 接口
 *
 * 负责药房（pharmacies）表的数据访问操作。药房是系统中药品分发和管理的场所。
 * 当前该接口仅继承 MyBatis-Plus 的 BaseMapper，所有 CRUD 操作均使用 MyBatis-Plus
 * 自动生成的基础方法（insert、update、delete、selectById 等）。
 * 如果后续需要自定义药房相关的复杂查询（如按位置、营业状态筛选），可在此接口中添加。
 *
 * 对应实体：Pharmacy
 * 操作表：pharmacies（药房信息表）
 * 主要关联表：medication_orders（处方订单，通过 pharmacy_id 关联）
 */
@Mapper
public interface PharmacyMapper extends BaseMapper<Pharmacy> {
}
