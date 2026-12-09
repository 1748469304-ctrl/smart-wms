#!/usr/bin/env python3
"""生成 P1 的实体类、Mapper 接口与常量类（结构固定的样板代码，避免手写重复）。"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/java/com/smartwms/wms"

ENTITIES = {
    "WmsOwner": ("wms_owner", "货主", [
        ("String", "ownerCode", "货主编码"), ("String", "ownerName", "货主名称"),
        ("String", "contact", "联系人"), ("String", "phone", "联系电话"),
        ("Integer", "status", "1启用 0停用"), ("String", "remark", None)]),
    "WmsDock": ("wms_dock", "口岸（仓库装卸作业口/月台）", [
        ("Long", "warehouseId", "所属仓库"), ("String", "dockCode", "口岸编码"), ("String", "dockName", "口岸名称"),
        ("Integer", "dockType", "1收货口 2发货口 3双向"), ("Integer", "status", "1启用 0停用"), ("String", "remark", None)]),
    "WmsWave": ("wms_wave", "波次", [
        ("String", "waveNo", "波次号"), ("Long", "warehouseId", "所属仓库"), ("Long", "dockId", "发货口岸"),
        ("Integer", "status", "0待拣货 1拣货中 2已完成 3已取消"), ("Integer", "orderCount", "出库单数"),
        ("Integer", "totalQty", "应拣总数量"), ("String", "remark", None)]),
    "WmsPickTask": ("wms_pick_task", "拣货任务", [
        ("Long", "waveId", "波次ID"), ("Long", "outboundId", "出库单ID"), ("Long", "detailId", "出库单明细ID"),
        ("Long", "skuId", "商品ID"), ("Long", "locationId", "拣货库位ID"), ("Integer", "pickQty", "应拣数量"),
        ("Integer", "pickedQty", "实拣数量"), ("Integer", "pickSeq", "拣货顺序(取库位拣货序号)"),
        ("Integer", "status", "0待拣 1已拣 2缺货"), ("String", "picker", "拣货人"),
        ("LocalDateTime", "pickTime", "拣货时间")]),
    "WmsPackage": ("wms_package", "出库包裹", [
        ("Long", "outboundId", "出库单ID"), ("String", "packageNo", "包裹号"),
        ("java.math.BigDecimal", "lengthCm", "长(cm)"), ("java.math.BigDecimal", "widthCm", "宽(cm)"),
        ("java.math.BigDecimal", "heightCm", "高(cm)"), ("java.math.BigDecimal", "weightKg", "重量(kg)"),
        ("String", "carrier", "承运商"), ("String", "trackingNo", "物流运单号"), ("Integer", "status", "0已打包 1已发货")]),
    "SysPrintLog": ("sys_print_log", "打印记录", [
        ("String", "bizType", "INBOUND/OUTBOUND/WAVE/SKU_LABEL/LOCATION_LABEL"), ("String", "bizNo", "业务单号"),
        ("String", "template", "模板"), ("String", "operator", "操作人")]),
}

for name, (table, comment, fields) in ENTITIES.items():
    needs_time = any(t == "LocalDateTime" for _, t, _ in fields)
    lines = [f"package com.smartwms.wms.entity;\n"]
    if needs_time:
        lines.append("import com.fasterxml.jackson.annotation.JsonFormat;\nimport java.time.LocalDateTime;\n")
    lines += ["import com.baomidou.mybatisplus.annotation.TableName;\n", "import lombok.Data;\n",
              "import lombok.EqualsAndHashCode;\n", f"\n/**\n * {comment}\n */\n", "@Data\n",
              "@EqualsAndHashCode(callSuper = true)\n", f'@TableName("{table}")\n',
              f"public class {name} extends BaseEntity {{\n"]
    for ftype, fname, fcomment in fields:
        if fcomment:
            lines.append(f"    /** {fcomment} */\n")
        if ftype == "LocalDateTime":
            lines.append('    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")\n')
        lines.append(f"    private {ftype} {fname};\n\n")
    lines.append("}\n")
    if name == "SysPrintLog":
        # 打印记录随主键自增、不做逻辑删除，去掉 BaseEntity 里的 del_flag 映射
        text = "".join(lines).replace(
            "public class SysPrintLog extends BaseEntity {\n",
            "public class SysPrintLog extends BaseEntity {\n\n"
            "    @com.baomidou.mybatisplus.annotation.TableField(exist = false)\n    private Integer delFlag;\n")
        text = text.replace("@EqualsAndHashCode(callSuper = true)\n", "")
        (ROOT / "entity" / f"{name}.java").write_text(text)
    else:
        (ROOT / "entity" / f"{name}.java").write_text("".join(lines))

MAPPER_TABLE = {
    "WmsOwner": "wms_owner", "WmsDock": "wms_dock", "WmsWave": "wms_wave", "WmsPickTask": "wms_pick_task",
    "WmsPackage": "wms_package", "SysPrintLog": "sys_print_log",
}
for name in MAPPER_TABLE:
    (ROOT / "mapper" / f"{name}Mapper.java").write_text(
        "package com.smartwms.wms.mapper;\n\n"
        "import com.baomidou.mybatisplus.core.mapper.BaseMapper;\n"
        "import com.smartwms.wms.entity." + name + ";\n"
        "import org.apache.ibatis.annotations.Mapper;\n\n"
        "/**\n * " + name + " 表数据访问\n */\n"
        "@Mapper\n"
        f"public interface {name}Mapper extends BaseMapper<{name}> {{\n}}\n")

(ROOT / "common" / "WmsStatus.java").write_text('''package com.smartwms.wms.common;

/**
 * 单据状态常量。取值与数据库列注释、前端状态字典保持一致。
 * 入库/出库沿用原有 0/1/2 取值以保证存量数据与已有接口兼容，新增的中间状态使用 3/4/5。
 */
public final class WmsStatus {

    private WmsStatus() {
    }

    /** 入库单：0待收货 3已收货待上架 1已上架 2已取消 */
    public static final int INBOUND_PENDING_RECEIVE = 0;
    public static final int INBOUND_PUTTING = 3;
    public static final int INBOUND_DONE = 1;
    public static final int INBOUND_CANCELLED = 2;

    /** 出库单：0待拣货 3拣货中 4待打包 5待发货(已打包) 1已发货 2已取消 */
    public static final int OUTBOUND_PENDING_PICK = 0;
    public static final int OUTBOUND_PICKING = 3;
    public static final int OUTBOUND_PENDING_PACK = 4;
    public static final int OUTBOUND_PENDING_SHIP = 5;
    public static final int OUTBOUND_SHIPPED = 1;
    public static final int OUTBOUND_CANCELLED = 2;

    /** 波次：0待拣货 1拣货中 2已完成 3已取消 */
    public static final int WAVE_PENDING = 0;
    public static final int WAVE_PICKING = 1;
    public static final int WAVE_DONE = 2;
    public static final int WAVE_CANCELLED = 3;

    /** 拣货任务：0待拣 1已拣 2缺货 */
    public static final int TASK_PENDING = 0;
    public static final int TASK_PICKED = 1;
    public static final int TASK_SHORTAGE = 2;

    /** 调拨单：0待执行 1已完成 2已取消 */
    public static final int TRANSFER_PENDING = 0;
    public static final int TRANSFER_DONE = 1;
    public static final int TRANSFER_CANCELLED = 2;

    /** 收货暂存库位编码（收货与上架分离时的中转库位） */
    public static final String STAGE_IN_LOCATION = "STAGE-IN";
}
''')
print("generated:", len(ENTITIES), "entities,", len(MAPPER_TABLE), "mappers")
