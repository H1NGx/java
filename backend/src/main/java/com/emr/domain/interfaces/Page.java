package com.emr.domain.interfaces;

/**
 * 兼容旧代码的页面接口；语义与 UML 中 PageInterface 一致。
 *
 * <p>该接口直接继承 {@link PageInterface}，为了兼容旧版代码中直接引用 {@code Page}
 * 类型的地方而保留。新代码应优先使用 {@link PageInterface} 以保持与 UML 设计一致。
 *
 * <p>Page 本身不添加任何额外方法，仅作为 PageInterface 的别名存在，
 * 降低了从旧代码迁移到新设计的成本。
 *
 * @author EMR Team
 */
public interface Page extends PageInterface {
}
