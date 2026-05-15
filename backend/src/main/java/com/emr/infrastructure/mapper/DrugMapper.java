package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Drug;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface DrugMapper extends BaseMapper<Drug> {

    @Update("UPDATE medications SET stock = stock - #{quantity} WHERE medication_id = #{drugId} AND stock >= #{quantity}")
    int deductStock(@Param("drugId") Long drugId, @Param("quantity") Integer quantity);

    @Update("UPDATE medications SET stock = stock + #{quantity} WHERE medication_id = #{drugId}")
    int addStock(@Param("drugId") Long drugId, @Param("quantity") Integer quantity);
}
