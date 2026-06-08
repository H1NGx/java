package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Drug;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 药品库存 Mapper 接口
 *
 * 负责药品（medications）表的库存管理操作，包括药品库存扣减（开药时）和库存增加（退药/退货时）。
 * 注意：该接口虽然命名为 DrugMapper，但实际操作的是 medications 表。
 * 继承 MyBatis-Plus 的 BaseMapper，自动获得基础 CRUD 能力。
 *
 * 对应实体：Drug
 * 操作表：medications（药品信息表）
 * 主要关联表：order_detail（处方明细）
 */
@Mapper
public interface DrugMapper extends BaseMapper<Drug> {

    /**
     * 从指定药品的库存中扣减指定数量（用于开药时的库存扣减）
     *
     * 带有安全校验：仅当 stock >= quantity 时才执行更新，防止库存为负。
     * 如果库存不足，更新不会生效（返回0），调用方可根据返回值判断扣减是否成功。
     *
     * 对应的 SQL：UPDATE medications SET stock = stock - #{quantity} WHERE medication_id = #{drugId} AND stock >= #{quantity}
     *
     * @param drugId   药品唯一标识ID（对应 medications 表的 medication_id）
     * @param quantity 扣减数量
     * @return 被更新的记录数量（1表示成功扣减，0表示库存不足）
     */
    @Update("UPDATE medications SET stock = stock - #{quantity} WHERE medication_id = #{drugId} AND stock >= #{quantity}")
    int deductStock(@Param("drugId") Long drugId, @Param("quantity") Integer quantity);

    /**
     * 向指定药品的库存中增加指定数量（用于退药或补货时的库存增加）
     *
     * 无条件增加库存，适用于退药、退货、补货等场景。
     *
     * 对应的 SQL：UPDATE medications SET stock = stock + #{quantity} WHERE medication_id = #{drugId}
     *
     * @param drugId   药品唯一标识ID（对应 medications 表的 medication_id）
     * @param quantity 增加数量
     * @return 被更新的记录数量
     */
    @Update("UPDATE medications SET stock = stock + #{quantity} WHERE medication_id = #{drugId}")
    int addStock(@Param("drugId") Long drugId, @Param("quantity") Integer quantity);
}
