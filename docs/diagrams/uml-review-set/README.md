# UML 审阅图集

本目录包含一组可用 draw.io / diagrams.net 打开的 UML 图，用于人工检查。

## 文件

- `emr-uml-review-set.drawio`：一个 draw.io 文件，包含 4 个页面：
  - `实体类图`
  - `预约活动图`
  - `医生开处方顺序图`
  - `部署图`

## 线条语义

类图中使用的 UML 线条语义：

- 实线 + 空心三角：继承 / 泛化，例如 `Doctor -> User`
- 虚线 + 开箭头：依赖，例如 `Doctor -> DoctorAccount`
- 普通实线：关联，例如 `Patient -- Appointment`
- 实线 + 实心菱形：组合，例如 `MedicationOrder *-- OrderDetail`
- 虚线 + 空心三角：实现接口，后续画边界类/控制类图时使用

## 说明

这组图不是从零凭空画的，而是按原项目 Rose 模型中的实体关系和当前新项目业务流程整理出来的审阅版。后续如果要做最终课程报告版，建议继续按原项目 `.mdl` 中的关系类型逐张复刻。
