package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Pharmacy;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PharmacyMapper extends BaseMapper<Pharmacy> {
}
