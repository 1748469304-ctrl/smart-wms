#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""精简后系统的 AI 辅助、通知与缓存冒烟测试。

仅用标准库；会真实写入带 SMOKE-TEST 标识的测试单据，并在完成后取消。
用法：先启动后端（8080），再执行 python3 scripts/smoke_test_p2p5.py
可选环境变量：WMS_OMS_CALLBACK_FILE（OMS 回调落盘文件）
"""
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import smoke_test as s  # 复用登录、请求封装与断言

BASE = s.BASE


def raw(method, path, headers=None, data=None, timeout=30):
    """返回 (HTTP状态码, 文本, 响应头)，用于视觉识别等非标准 JSON 请求。"""
    req = urllib.request.Request(BASE + path, data=data, method=method)
    for k, v in (headers or {}).items():
        req.add_header(k, v)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return resp.status, resp.read().decode("utf-8", "replace"), dict(resp.headers)
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf-8", "replace"), dict(e.headers)
    except Exception as e:  # noqa: BLE001
        return 0, str(e), {}


def code_of(text):
    try:
        return json.loads(text).get("code")
    except Exception:  # noqa: BLE001
        return None


def main():
    print("== 登录 ==")
    s.must("管理员登录", s.call("POST", "/auth/login", {"username": s.USER, "password": s.PWD}))
    _, body = s.call("POST", "/auth/login", {"username": s.USER, "password": s.PWD})
    token = (body or {}).get("data", {}).get("token", "")
    s.TOKEN = token

    print("\n== AI 辅助分析 ==")
    d = s.must("推荐上架库位", s.call("GET", "/ai/assist/recommend-location?skuId=1&qty=10"))
    recs = d.get("recommendations", [])
    s.step("返回最优库位且候选不超过 3 个", bool(d.get("bestLocationCode")) and 1 <= len(recs) <= 3, str(d)[:200])
    s.step("推荐结果带理由", all(r.get("reasons") for r in recs), str(recs)[:200])
    s.step("暂存位不会被推荐", all(r.get("locationCode") != "STAGE-IN" for r in recs))
    s.step("不存在的商品被拒绝", s.call("GET", "/ai/assist/recommend-location?skuId=999999", expect_ok=False)[0])

    # 建一张出库单并入波，用于拣货路线
    q = s.must("库存查询", s.call("GET", "/inventory/page?pageNum=1&pageSize=100"))
    inv = [r for r in q.get("records", []) if r.get("quantity", 0) >= 2 and r.get("locationCode") != "STAGE-IN"]
    s.step("存在可用于建波的库存", bool(inv), str(q)[:200])
    if inv:
        line = {"skuId": inv[0]["skuId"], "locationId": inv[0]["locationId"], "planQty": 1}
        oid = s.must("创建出库单（路线测试）",
                     s.call("POST", "/outbound", {"customer": "SMOKE-TEST 路线", "lines": [line]}))
        wid = s.must("创建波次", s.call("POST", "/wave", {"outboundIds": [oid]}))
        route = s.must("AI 拣货路线规划", s.call("GET", f"/ai/assist/pick-route/{wid}"))
        s.step("路线步骤有序号、库位、数量", route.get("stepCount", 0) >= 1
               and all({"order", "locationCode", "qty"} <= set(x) for x in route.get("steps", [])), str(route)[:200])
        s.step("没有待拣任务的波次被拒绝", s.call("GET", "/ai/assist/pick-route/999999", expect_ok=False)[0])
        s.must("取消波次（清理）", s.call("POST", f"/wave/{wid}/cancel"))
        s.must("取消出库单（清理）", s.call("POST", f"/outbound/{oid}/cancel"))

    abc = s.must("ABC 分类分析", s.call("GET", "/ai/assist/abc?days=365"))
    s.step("ABC 结果含 A/B/C 计数", set(abc.get("classCount", {}).keys()) == {"A", "B", "C"}, str(abc)[:200])
    s.step("ABC 分类累计占比为 A→B→C", [x.get("abcClass") for x in abc.get("items", [])]
           == sorted([x.get("abcClass") for x in abc.get("items", [])]), str(abc.get("items"))[:200])
    t = s.must("周转率分析", s.call("GET", "/ai/assist/turnover?days=365"))
    s.step("周转率含平均库存与滞销清单", "avgTurnoverRate" in t and isinstance(t.get("staleItems"), list), str(t)[:200])
    low = s.must("低库存清单", s.call("GET", "/ai/assist/low-stock"))
    s.step("低库存每行带补货缺口", all("gap" in x for x in low), str(low)[:200])
    st, text, _ = raw("POST", "/ai/assist/vision/inbound-note", {"Authorization": token,
                      "Content-Type": "application/x-www-form-urlencoded"}, b"file=x")
    s.step("视觉识别输入非法时给出可读错误", st == 200 and code_of(text) != 200, text[:160])

    print("\n== 站内通知 ==")
    note = s.must("通知列表", s.call("GET", "/notification/page?pageNum=1&pageSize=5"))
    s.step("通知分页结构正确", isinstance(note.get("records"), list), str(note)[:200])
    unread = s.must("未读数量", s.call("GET", "/notification/unread-count"))
    s.step("未读数量结构正确", isinstance(unread.get("unread"), int), str(unread))
    s.must("通知全部标记已读", s.call("PUT", "/notification/read-all"))


def perf():
    print("\n== Redis 缓存 ==")
    t = []
    for _ in range(6):
        a = time.perf_counter()
        s.call("GET", "/dashboard/stats")
        t.append((time.perf_counter() - a) * 1000)
    cold, warm = t[0], sorted(t[2:])[len(t[2:]) // 2]
    r = subprocess.run(["redis-cli", "-p", "6379", "EXISTS", "dashboardStats::stats"], capture_output=True, text=True)
    s.step("看板结果已写入 Redis", r.stdout.strip() == "1", r.stdout.strip() or r.stderr[:100])
    subprocess.run(["redis-cli", "-p", "6379", "DEL", "dashboardStats::stats"], capture_output=True, text=True)
    print(f"  看板耗时：首次 {cold:.1f} ms，命中缓存后中位数 {warm:.1f} ms（共 {len(t)} 次）")


if __name__ == "__main__":
    main()
    perf()
    print("\n== 汇总 ==")
    print(f"  通过 {s.PASSED} 项，失败 {s.FAILED} 项")
    sys.exit(1 if s.FAILED else 0)
