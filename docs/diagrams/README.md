# UML 图说明

本目录用于保存根据当前代码生成或整理的 UML 图。

## 当前文件

- `core-domain-class.svg`：核心领域类图预览版，可直接用浏览器打开并放大检查。
- `core-domain-class.drawio`：核心领域类图可编辑版，可用 diagrams.net / draw.io 打开。
- `core-domain-class.puml`：核心领域类图 PlantUML 源文件，是当前最规范的 UML 基准版本。
- `uml-compliance-review.md`：UML 规范审查说明，记录已修正点和仍需注意的问题。

## 图的依据

核心领域类图主要依据这些代码整理：

- `backend/src/main/java/com/emr/domain/entity/Patient.java`
- `backend/src/main/java/com/emr/domain/entity/Doctor.java`
- `backend/src/main/java/com/emr/domain/entity/Appointment.java`
- `backend/src/main/java/com/emr/domain/entity/MedicalRecord.java`
- `backend/src/main/java/com/emr/domain/entity/MedicationOrder.java`
- `backend/src/main/java/com/emr/domain/entity/OrderDetail.java`
- `backend/src/main/java/com/emr/domain/entity/AdmissionRecord.java`
- `backend/src/main/java/com/emr/domain/entity/Department.java`
- `backend/src/main/java/com/emr/domain/entity/Ward.java`
- `backend/src/main/java/com/emr/domain/entity/Drug.java`
- `backend/src/main/java/com/emr/domain/entity/Pharmacy.java`

## 查看方式

推荐先打开 `core-domain-class.svg` 检查内容。如果需要编辑布局或修改字段，再打开 `core-domain-class.drawio`。

如果要放入正式课程报告，建议以 `core-domain-class.puml` 为准重新导出图片，避免手工绘图过程中引入不规范符号。
