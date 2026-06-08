package com.emr.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.emr.domain.entity.Department;
import org.apache.ibatis.annotations.Mapper;

/**
 * 科室信息 Mapper 接口
 *
 * 负责科室（department）表的数据访问操作。科室是医院的组织架构基础单元，
 * 医生、护士均归属于某个科室。
 * 当前该接口仅继承 MyBatis-Plus 的 BaseMapper，所有 CRUD 操作均使用 MyBatis-Plus
 * 自动生成的基础方法（insert、update、delete、selectById、selectList 等）。
 * 如果后续需要自定义科室相关的复杂查询（如按位置筛选、统计科室人数等），可在此接口中添加。
 *
 * 对应实体：Department
 * 操作表：department（科室信息表）
 * 主要关联表：doctors（医生）、nurses（护士）
 */
@Mapper
public interface DepartmentMapper extends BaseMapper<Department> {
}
