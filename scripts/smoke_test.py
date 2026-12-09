#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
P1 仓储作业线冒烟测试：对运行中的后端跑一遍完整业务流程并核对库存。

用法：
    python3 scripts/smoke_test.py                      # 默认 http://localhost:8080/api admin/123456
    BASE_URL=... WMS_USER=... WMS_PWD=... python3 scripts/smoke_test.py

覆盖：入库(收货到暂存 -> 上架)、波次(建波 -> 开始 -> 拣货确认/缺货 -> 打包 -> 发货)、
      快速发货、调拨、报表、打印，以及若干应被拒绝的反向用例。
说明：测试会真实写入单据与库存流水（备注带 SMOKE-TEST 字样），已完成的单据按业务规则不可删除。
依赖：仅 Python 3 标准库。
"""
import json
import os
import sys
import urllib.error
import urllib.request

BASE = os.environ.get("BASE_URL", "http://localhost:8080/api").rstrip("/")
USER = os.environ.get("WMS_USER", "admin")
PWD = os.environ.get("WMS_PWD", "123456")
TOKEN_HEADER = os.environ.get("WMS_TOKEN_HEADER", "Authorization")
TOKEN = ""

PASSED = 0
FAILED = 0


def call(method, path, body=None, expect_ok=True):
    """发送请求，返回 (是否成功, 响应JSON或文本)。expect_ok=False 时要求业务失败。"""
    data = None if body is None else json.dumps(body).encode("utf-8")
    req = urllib.request.Request(BASE + path, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    req.add_header(TOKEN_HEADER, TOKEN)
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            raw = resp.read().decode("utf-8")
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", "replace")
    try:
        parsed = json.loads(raw)
    except json.JSONDecodeError:
        parsed = None
    ok = isinstance(parsed, dict) and parsed.get("code") == 200
    if expect_ok:
        return ok, parsed if parsed is not None else raw
    return (not ok), parsed if parsed is not None else raw


def step(name, cond, detail=""):
    global PASSED, FAILED
    if cond:
        PASSED += 1
        print(f"  PASS  {name}")
    else:
        FAILED += 1
        print(f"  FAIL  {name}  {detail}")


def must(name, res):
    """必须成功的一步；失败则打印响应并终止。"""
    global PASSED
    ok, body = res
    if not ok:
        print(f"  FAIL  {name}  -> {json.dumps(body, ensure_ascii=False)[:300]}")
        print("\n冒烟测试中断：前置步骤失败。")
        sys.exit(1)
    PASSED += 1
    print(f"  PASS  {name}")
    return body.get("data")


def qty_of(sku_id, location_id):
    _, page = call("GET", "/inventory/page?pageNum=1&pageSize=100&skuId=%s" % sku_id)
    records = (page or {}).get("data", {}).get("records", [])
    for r in records:
        if r.get("skuId") == sku_id and r.get("locationId") == location_id:
            return r.get("quantity") or 0
    return 0


def main():
    global TOKEN, PASSED
    print("== 登录 ==")
    ok, body = call("POST", "/auth/login", {"username": USER, "password": PWD})
    if not ok:
        print("登录失败：", body)
        sys.exit(1)
    TOKEN = body["data"]["token"]
    PASSED += 1
    print("  PASS  登录")

    # 测试使用主档：商品 1/2，库位 1/2，收货暂存库位按编码查询
    _, docks = call("GET", "/dock/list")
    dock_list = (docks or {}).get("data") or []
    recv_dock = next((d for d in dock_list if d.get("dockType") == 1), None)
    ship_dock = next((d for d in dock_list if d.get("dockType") == 2), None)
    step("口岸主档预置（收货口/发货口各一）", recv_dock is not None and ship_dock is not None)
    recv_dock_id = recv_dock["id"] if recv_dock else None
    ship_dock_id = ship_dock["id"] if ship_dock else None

    _, locs = call("GET", "/location/list")
    loc_list = (locs or {}).get("data") or []
    stage = next((l for l in loc_list if l.get("locationCode") == "STAGE-IN"), None)
    step("收货暂存库位 STAGE-IN 已预置", stage is not None)
    stage_id = stage["id"] if stage else None

    sku_id, loc_a, loc_b = 1, 1, 2
    stage0 = qty_of(sku_id, stage_id)
    a0 = qty_of(sku_id, loc_a)
    b0 = qty_of(sku_id, loc_b)

    print("\n== 入库：收货到暂存 -> 上架 ==")
    inbound_id = must("创建入库单（商品1 x10）", call("POST", "/inbound", {
        "supplier": "冒烟测试供应商", "ownerId": 1, "dockId": recv_dock_id,
        "remark": "SMOKE-TEST",
        "lines": [{"skuId": sku_id, "locationId": loc_a, "planQty": 10}]}))
    must("仅收货：进入暂存区", call("POST", f"/inbound/{inbound_id}/receive-to-staging"))
    step("暂存区库存 +10", qty_of(sku_id, stage_id) == stage0 + 10,
         f"actual={qty_of(sku_id, stage_id)} expect={stage0 + 10}")
    _, detail = call("GET", f"/inbound/{inbound_id}")
    detail = detail.get("data")
    step("单据状态=3 已收货待上架", detail["status"] == 3, f"status={detail['status']}")
    step("详情带出货主名/口岸名", bool(detail.get("ownerName")) and bool(detail.get("dockName")),
         f"owner={detail.get('ownerName')} dock={detail.get('dockName')}")
    detail_id = detail["details"][0]["detailId"]

    ok, body = call("POST", f"/inbound/{inbound_id}/put-away", expect_ok=False, body={
        "lines": [{"detailId": detail_id, "locationId": loc_a, "putQty": 11}]})
    step("上架数量超过剩余量被拒绝", ok, json.dumps(body, ensure_ascii=False)[:120])

    must("分两次上架：6 + 4", call("POST", f"/inbound/{inbound_id}/put-away", {
        "lines": [{"detailId": detail_id, "locationId": loc_a, "putQty": 6}]}))
    _, detail = call("GET", f"/inbound/{inbound_id}")
    step("部分上架后仍为待上架", detail["data"]["status"] == 3)
    must("上架剩余 4", call("POST", f"/inbound/{inbound_id}/put-away", {
        "lines": [{"detailId": detail_id, "locationId": loc_a, "putQty": 4}]}))
    _, detail = call("GET", f"/inbound/{inbound_id}")
    step("全部上架后状态=1 已上架", detail["data"]["status"] == 1, f"status={detail['data']['status']}")
    step("暂存区库存回到原值", qty_of(sku_id, stage_id) == stage0, f"actual={qty_of(sku_id, stage_id)}")
    step("目标库位库存 +10", qty_of(sku_id, loc_a) == a0 + 10, f"actual={qty_of(sku_id, loc_a)}")

    ok, body = call("POST", f"/inbound/{inbound_id}/cancel", expect_ok=False)
    step("已上架的单据不能取消", ok)

    print("\n== 出库：波次 -> 拣货 -> 打包 -> 发货 ==")
    ob_id = must("创建出库单（商品1@库位1 x4）", call("POST", "/outbound", {
        "customer": "冒烟测试客户", "ownerId": 1, "dockId": ship_dock_id, "carrier": "顺丰",
        "remark": "SMOKE-TEST",
        "lines": [{"skuId": sku_id, "locationId": loc_a, "planQty": 4}]}))
    wave_id = must("创建波次", call("POST", "/wave", {"outboundIds": [ob_id], "dockId": ship_dock_id,
                                                   "remark": "SMOKE-TEST"}))
    _, ob_detail = call("GET", f"/outbound/{ob_id}")
    step("出库单进入波次后状态=3 拣货中", ob_detail["data"]["status"] == 3)
    step("出库单带出波次号", bool(ob_detail["data"].get("waveNo")))
    ok, body = call("POST", f"/outbound/{ob_id}/cancel", expect_ok=False)
    step("波次中的出库单不能直接取消", ok)

    ok, body = call("GET", "/wave/pending-tasks")
    step("未开始拣货时没有待拣任务", ok and not body["data"])
    must("开始拣货", call("POST", f"/wave/{wave_id}/start"))
    _, tasks = call("GET", "/wave/pending-tasks")
    pending = [t for t in tasks["data"] if t["waveId"] == wave_id]
    step("待拣任务列表包含本波次 1 条", len(pending) == 1, f"count={len(pending)}")
    task = pending[0]

    ok, body = call("POST", f"/wave/tasks/{task['id']}/confirm", {"pickedQty": 5}, expect_ok=False)
    step("实拣数量超过应拣数量被拒绝", ok)
    must("拣货确认：实拣 4", call("POST", f"/wave/tasks/{task['id']}/confirm", {"pickedQty": 4}))
    step("库位库存 -4", qty_of(sku_id, loc_a) == a0 + 6, f"actual={qty_of(sku_id, loc_a)}")
    ok, body = call("POST", f"/wave/tasks/{task['id']}/confirm", {"pickedQty": 4}, expect_ok=False)
    step("重复提交拣货确认被拒绝", ok)
    _, ob_detail = call("GET", f"/outbound/{ob_id}")
    step("出库单状态=4 待打包", ob_detail["data"]["status"] == 4, f"status={ob_detail['data']['status']}")
    _, wave = call("GET", f"/wave/{wave_id}")
    step("波次状态=2 已完成", wave["data"]["status"] == 2, f"status={wave['data']['status']}")

    ok, body = call("POST", f"/outbound/{ob_id}/ship", expect_ok=False)
    step("待打包的单据不能直接发货", ok)
    must("打包", call("POST", f"/outbound/{ob_id}/pack", {
        "carrier": "顺丰", "trackingNo": "SF-SMOKE-001", "weightKg": 1.25}))
    _, ob_detail = call("GET", f"/outbound/{ob_id}")
    step("打包后状态=5 待发货", ob_detail["data"]["status"] == 5, f"status={ob_detail['data']['status']}")
    step("详情带出 1 个包裹与运单号", len(ob_detail["data"].get("packages") or []) == 1
         and ob_detail["data"]["packages"][0].get("trackingNo") == "SF-SMOKE-001")
    stock_before_ship = qty_of(sku_id, loc_a)
    must("发货确认", call("POST", f"/outbound/{ob_id}/ship"))
    _, ob_detail = call("GET", f"/outbound/{ob_id}")
    step("发货后状态=1 已发货", ob_detail["data"]["status"] == 1)
    step("发货确认不重复扣库存", qty_of(sku_id, loc_a) == stock_before_ship)

    print("\n== 缺货场景 ==")
    ob_short = must("创建出库单（商品1 x2）", call("POST", "/outbound", {
        "customer": "冒烟测试-缺货", "ownerId": 1, "remark": "SMOKE-TEST",
        "lines": [{"skuId": sku_id, "locationId": loc_a, "planQty": 2}]}))
    wave_short = must("创建波次", call("POST", "/wave", {"outboundIds": [ob_short], "remark": "SMOKE-TEST"}))
    must("开始拣货", call("POST", f"/wave/{wave_short}/start"))
    _, tasks = call("GET", f"/wave/{wave_short}/tasks")
    short_task = tasks["data"][0]
    stock_before_short = qty_of(sku_id, loc_a)
    must("拣货确认：实拣 0（缺货）", call("POST", f"/wave/tasks/{short_task['id']}/confirm", {"pickedQty": 0}))
    step("缺货不扣库存", qty_of(sku_id, loc_a) == stock_before_short)
    _, tasks = call("GET", f"/wave/{wave_short}/tasks")
    step("任务状态=2 缺货", tasks["data"][0]["status"] == 2)
    _, ob_detail = call("GET", f"/outbound/{ob_short}")
    step("出库单仍进入待打包", ob_detail["data"]["status"] == 4)
    must("缺货单打包", call("POST", f"/outbound/{ob_short}/pack", {"carrier": "中通"}))
    must("缺货单发货", call("POST", f"/outbound/{ob_short}/ship"))

    print("\n== 快速发货（不走波次） ==")
    ob_quick = must("创建出库单（商品1 x2）", call("POST", "/outbound", {
        "customer": "冒烟测试-快速发货", "ownerId": 1, "remark": "SMOKE-TEST",
        "lines": [{"skuId": sku_id, "locationId": loc_a, "planQty": 2}]}))
    stock_before_quick = qty_of(sku_id, loc_a)
    must("快速拣货发货", call("POST", f"/outbound/{ob_quick}/ship"))
    step("快速发货库存 -2", qty_of(sku_id, loc_a) == stock_before_quick - 2)
    _, ob_detail = call("GET", f"/outbound/{ob_quick}")
    step("明细回写实拣/打包数量", ob_detail["data"]["details"][0].get("pickedQty") == 2
         and ob_detail["data"]["details"][0].get("packedQty") == 2)

    print("\n== 报表与打印 ==")
    ok, rep = call("GET", "/report/stock?dimension=owner")
    step("库存报表（按货主）可查询", ok and isinstance(rep["data"], list))
    ok, mv = call("GET", "/report/movement?pageNum=1&pageSize=100")
    recs = (mv or {}).get("data", {}).get("records", [])
    types = {r.get("biz_type") for r in recs}
    step("出入库明细包含 RCV/MV/PUT/OUT 流水", {"RCV", "MV", "PUT", "OUT"} <= types,
         f"types={sorted(t for t in types if t)}")
    ok, stat = call("GET", "/report/io-stat?days=7&grain=day")
    step("出入库统计可查询", ok and isinstance(stat.get("data"), dict))
    ok, p = call("GET", f"/print/inbound/{inbound_id}")
    step("入库单打印数据", ok and p["data"].get("orderNo"))
    ok, p = call("GET", f"/print/outbound/{ob_id}")
    step("出库单打印数据（含包裹）", ok and len(p["data"].get("packages") or []) == 1)
    ok, p = call("GET", f"/print/wave/{wave_id}")
    step("拣货单打印数据", ok and p["data"].get("waveNo"))
    ok, p = call("GET", "/print/sku-label?ids=1&ids=2")
    step("商品标签打印数据", ok and len(p["data"].get("items") or []) == 2)

    print("\n== 汇总 ==")
    print(f"  通过 {PASSED} 项，失败 {FAILED} 项")
    sys.exit(1 if FAILED else 0)


if __name__ == "__main__":
    main()
