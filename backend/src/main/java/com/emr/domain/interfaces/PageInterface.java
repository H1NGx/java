package com.emr.domain.interfaces;

/**
 * 对应 UML 中的 PageInterface，前端 Vue 页面组件实现实际 showPage 行为。
 *
 * <p>在系统架构中，PageInterface 是前端页面的抽象表示。后端领域层通过此接口
 * 定义页面的统一行为契约，而具体的前端页面组件（Vue 组件）作为该接口的实现方，
 * 在用户导航到对应页面时执行 {@link #showPage()} 方法完成页面渲染和初始化。
 *
 * <p>此设计遵循依赖倒置原则，后端业务逻辑不需要知道前端的具体实现细节，
 * 只需依赖 PageInterface 抽象即可完成页面流程控制。
 *
 * @author EMR Team
 */
public interface PageInterface {
    /**
     * 展示当前页面。由前端 Vue 页面组件实现，负责页面的渲染、数据加载和事件绑定。
     */
    void showPage();
}
