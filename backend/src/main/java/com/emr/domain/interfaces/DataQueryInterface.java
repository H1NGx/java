package com.emr.domain.interfaces;

/**
 * 对应 UML 中的数据查询接口。具体数据访问由 infrastructure/mapper 层实现。
 *
 * <p>该接口定义了领域层对数据查询的抽象契约。遵循依赖倒置原则（DIP），
 * 领域层仅依赖此接口定义，而不直接依赖底层 ORM（如 MyBatis Mapper）的具体实现。
 * infrastructure/mapper 层通过实现此接口（或其派生子接口）为领域层提供实际的数据访问能力。
 *
 * <p>当前为标记接口（Marker Interface），不包含任何方法签名。
 * 具体的数据查询方法应在子接口中按业务场景定义，遵循接口隔离原则（ISP）。
 *
 * @author EMR Team
 */
public interface DataQueryInterface {
}
