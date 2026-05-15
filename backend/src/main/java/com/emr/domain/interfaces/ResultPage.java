package com.emr.domain.interfaces;

/**
 * 结果页面接口 (文档 接口图 ResultPage)
 * 需要显示结果的页面实现ShowResult方法
 */
public interface ResultPage {
    void showResult(boolean success, String message);
}
