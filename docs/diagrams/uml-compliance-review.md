# UML 规范审查说明

## 审查结论

上一版图可以表达项目中的主要实体和关联，但不是严格意义上的规范 UML 类图。主要问题集中在 draw.io / SVG 表现层：使用了普通文本框和实心箭头，容易被误解为泛化、依赖或流程方向。

当前已将 `core-domain-class.puml` 修正为更符合 UML 类图规范的版本，作为后续正式出图的基准源文件。

## 已修正内容

1. 类结构采用三段式表达：
   - 类名
   - 属性
   - 操作

2. 属性格式统一为：

   ```text
   + 字段名: 类型
   ```

3. 操作格式统一为：

   ```text
   + 方法名(参数名: 参数类型): 返回类型
   ```

4. 普通业务关系使用 UML 关联线：

   ```text
   ClassA "1" -- "0..*" ClassB : relationName
   ```

5. 明确使用多重性：
   - `1`
   - `0..1`
   - `0..*`
   - `1..*`

6. 只有 `MedicationOrder` 与 `OrderDetail` 使用组合关系：

   ```text
   MedicationOrder "1" *-- "1..*" OrderDetail : contains
   ```

   依据是订单明细依附于药品订单存在，生命周期更接近组合关系。

## 仍需注意

1. 当前类图是“领域类图”，不是完整后端架构类图。
   - 它覆盖 `domain/entity` 中的核心实体。
   - 它没有展开 Controller、Service、Mapper 的调用关系。

2. 当前关系主要来自实体字段和数据库含义。
   - 例如 `patientId`、`doctorId`、`departmentId` 等字段被解释为类之间的关联。
   - 如果后续数据库增加显式外键或中间表，应同步更新图。

3. 目前 Java 实体类中有不少方法是占位式实现。
   - UML 中保留这些方法，是因为它们存在于代码中。
   - 如果后续重构为真正的领域服务方法，类图也应该同步调整。

4. draw.io 版需要按 `core-domain-class.puml` 再生成或手工调整。
   - 当前最规范的版本是 `core-domain-class.puml`。
   - `core-domain-class.svg` 和 `core-domain-class.drawio` 更适合作为初步查看版本。

## 推荐后续处理

正式提交课程报告前，建议以 `core-domain-class.puml` 为准重新导出一份 SVG/PNG，并将 draw.io 中的箭头改成普通关联线，避免老师从符号上误判关系类型。
