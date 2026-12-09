#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
接口核查脚本：逐个调用后端 44 个接口，输出 HTTP 状态与业务码。

用法：
    python3 scripts/api_audit.py            # 默认 http://localhost:8080/api
    BASE=http://127.0.0.1:8080/api python3 scripts/api_audit.py

前置：后端已启动、数据库已初始化、admin/keeper 密码均为 123456。
注意：会写入 AUDIT- 前缀的临时商品/库位/单据/用户，请在测试库执行，跑完按备份回滚。
"""
import json, urllib.request, urllib.error, time, sys

import os
BASE = os.environ.get("BASE", "http://localhost:8080/api")
results = []

def call(method, path, token=None, body=None, raw=False, timeout=10, label=None):
    url = BASE + path
    data = None
    headers = {}
    if body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    if token:
        headers["Authorization"] = token
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            txt = r.read().decode("utf-8", "ignore")
            status = r.status
            ctype = r.headers.get("Content-Type", "")
    except urllib.error.HTTPError as e:
        txt = e.read().decode("utf-8", "ignore")
        status = e.code
        ctype = e.headers.get("Content-Type", "")
    except Exception as e:
        results.append((label or f"{method} {path}", "EXC", str(e)))
        return None
    if raw:
        results.append((label or f"{method} {path}", status, txt[:80]))
        return txt
    try:
        j = json.loads(txt)
    except Exception:
        results.append((label or f"{method} {path}", status, "NON-JSON: " + txt[:60]))
        return None
    results.append((label or f"{method} {path}", status, j.get("code"), j.get("msg")))
    return j.get("data")

# ---------- auth ----------
admin = call("POST", "/auth/login", body={"username": "admin", "password": "123456"}, label="POST /auth/login (admin)")["token"]
keeper = call("POST", "/auth/login", body={"username": "keeper", "password": "123456"}, label="POST /auth/login (keeper)")["token"]
call("GET", "/auth/info", admin, label="GET /auth/info")
call("GET", "/auth/info")  # 未登录

# ---------- dashboard ----------
stats = call("GET", "/dashboard/stats", admin, label="GET /dashboard/stats")
call("GET", "/dashboard/events?token=" + admin, raw=True, timeout=3, label="GET /dashboard/events")
call("GET", "/dashboard/events?token=bad-token", raw=True, timeout=3, label="GET /dashboard/events (无效 token)")

# ---------- sku ----------
skus = call("GET", "/sku/list", admin)
sku_id_exist = skus[0]["id"] if skus else None
call("GET", "/sku/page?pageNum=1&pageSize=5", admin, label="GET /sku/page")
SUF = str(int(time.time()))[-6:]
new_sku = {"skuCode": "AUDIT-SKU-" + SUF, "skuName": "审计临时商品", "category": "测试", "unit": "个",
           "spec": "1*1", "safetyStock": 5, "status": 1, "remark": "接口审计临时数据"}
call("POST", "/sku", admin, new_sku, label="POST /sku")
page = call("GET", "/sku/page?pageNum=1&pageSize=500", admin)
tmp = [s for s in page["records"] if s["skuCode"] == "AUDIT-SKU-" + SUF]
tid = tmp[0]["id"]
call("PUT", "/sku", admin, {**tmp[0], "skuName": "审计临时商品-改"}, label="PUT /sku")
call("PUT", f"/sku/{tid}/status/0", admin, label="PUT /sku/{id}/status/{status}")
call("DELETE", f"/sku/{tid}", admin, label="DELETE /sku/{id}")
call("POST", "/sku", keeper, new_sku, label="POST /sku (keeper, 期望 403)")

# ---------- location ----------
locs = call("GET", "/location/list", admin)
loc_id_exist = locs[0]["id"] if locs else None
call("GET", "/location/page?pageNum=1&pageSize=5", admin, label="GET /location/page")
new_loc = {"locationCode": "AUDIT-LOC-" + SUF, "locationName": "审计库位", "area": "测试区",
           "capacity": 100, "status": 1}
call("POST", "/location", admin, new_loc, label="POST /location")
lp = call("GET", "/location/page?pageNum=1&pageSize=500", admin)
lrow = [s for s in lp["records"] if s["locationCode"] == "AUDIT-LOC-" + SUF][0]
call("PUT", "/location", admin, {**lrow, "locationName": "审计库位-改"}, label="PUT /location")
call("PUT", f"/location/{lrow['id']}/status/0", admin, label="PUT /location/{id}/status/{status}")
call("DELETE", f"/location/{lrow['id']}", admin, label="DELETE /location/{id}")

# ---------- inbound ----------
call("GET", "/inbound/page?pageNum=1&pageSize=5", admin, label="GET /inbound/page")
line = {"skuId": sku_id_exist, "locationId": loc_id_exist, "planQty": 3}
iid = call("POST", "/inbound", admin, {"warehouseId": 1, "supplier": "审计供应商", "remark": "接口审计", "lines": [line]}, label="POST /inbound")
call("GET", f"/inbound/{iid}", admin, label="GET /inbound/{id}")
call("POST", f"/inbound/{iid}/receive", admin, label="POST /inbound/{id}/receive")
call("POST", f"/inbound/{iid}/receive", admin, label="POST /inbound/{id}/receive (重复上架, 期望业务拦截)")
call("POST", f"/inbound/{iid}/cancel", admin, label="POST /inbound/{id}/cancel (已收货, 期望拦截)")
call("DELETE", f"/inbound/{iid}", admin, label="DELETE /inbound/{id} (已收货, 期望拦截)")
iid2 = call("POST", "/inbound", admin, {"warehouseId": 1, "supplier": "审计供应商2", "lines": [line]}, label="POST /inbound (2)")
call("POST", f"/inbound/{iid2}/cancel", admin, label="POST /inbound/{id}/cancel")
call("DELETE", f"/inbound/{iid2}", admin, label="DELETE /inbound/{id}")

# ---------- outbound ----------
call("GET", "/outbound/page?pageNum=1&pageSize=5", admin, label="GET /outbound/page")
oid = call("POST", "/outbound", admin, {"warehouseId": 1, "customer": "审计客户", "lines": [{"skuId": sku_id_exist, "locationId": loc_id_exist, "planQty": 1}]}, label="POST /outbound")
call("GET", f"/outbound/{oid}", admin, label="GET /outbound/{id}")
call("POST", f"/outbound/{oid}/ship", admin, label="POST /outbound/{id}/ship")
call("POST", f"/outbound/{oid}/ship", admin, label="POST /outbound/{id}/ship (重复发货, 期望拦截)")
call("DELETE", f"/outbound/{oid}", admin, label="DELETE /outbound/{id} (已发货, 期望拦截)")
oid2 = call("POST", "/outbound", admin, {"warehouseId": 1, "customer": "审计客户2", "lines": [{"skuId": sku_id_exist, "locationId": loc_id_exist, "planQty": 1}]}, label="POST /outbound (2)")
call("POST", f"/outbound/{oid2}/cancel", admin, label="POST /outbound/{id}/cancel")
call("DELETE", f"/outbound/{oid2}", admin, label="DELETE /outbound/{id}")
# 超卖预检
call("POST", "/outbound", admin, {"warehouseId": 1, "customer": "审计超卖", "lines": [{"skuId": sku_id_exist, "locationId": loc_id_exist, "planQty": 999999}]}, label="POST /outbound (库存不足, 期望拦截)")

# ---------- inventory ----------
call("GET", "/inventory/page?pageNum=1&pageSize=5", admin, label="GET /inventory/page")
call("GET", "/inventory/page?pageNum=1&pageSize=5&lowStockOnly=true", admin, label="GET /inventory/page?lowStockOnly=true")
call("GET", "/inventory/record/page?pageNum=1&pageSize=5", admin, label="GET /inventory/record/page")

# ---------- stocktake ----------
call("GET", "/stocktake/page?pageNum=1&pageSize=5", admin, label="GET /stocktake/page")
sid = call("POST", "/stocktake", admin, {"warehouseId": 1, "remark": "接口审计盘点", "lines": [{"skuId": sku_id_exist, "locationId": loc_id_exist}]}, label="POST /stocktake")
detail = call("GET", f"/stocktake/{sid}", admin, label="GET /stocktake/{id}")
lines = [{"detailId": d["detailId"], "countQty": (d.get("bookQty") or 0) + 1} for d in detail["details"]]
call("PUT", f"/stocktake/{sid}/count", admin, {"lines": lines}, label="PUT /stocktake/{id}/count")
call("PUT", f"/stocktake/{sid}/submit", admin, label="PUT /stocktake/{id}/submit")
call("PUT", f"/stocktake/{sid}/audit", keeper, label="PUT /stocktake/{id}/audit (keeper, 期望 403)")
call("PUT", f"/stocktake/{sid}/audit", admin, label="PUT /stocktake/{id}/audit")
call("PUT", f"/stocktake/{sid}/cancel", admin, label="PUT /stocktake/{id}/cancel (已审核, 期望拦截)")
sid2 = call("POST", "/stocktake", admin, {"warehouseId": 1, "lines": [{"skuId": sku_id_exist, "locationId": loc_id_exist}]}, label="POST /stocktake (2)")
call("PUT", f"/stocktake/{sid2}/cancel", admin, label="PUT /stocktake/{id}/cancel")

# ---------- user ----------
call("GET", "/user/page?pageNum=1&pageSize=5", admin, label="GET /user/page")
call("GET", "/user/page?pageNum=1&pageSize=5", keeper, label="GET /user/page (keeper, 期望 403)")
uid = call("POST", "/user", admin, {"username": "audit_tmp" + SUF, "realName": "审计临时用户", "password": "123456", "role": "KEEPER", "status": 1}, label="POST /user")
up = call("GET", "/user/page?pageNum=1&pageSize=50&keyword=audit_tmp" + SUF, admin)
call("PUT", f"/user/{up['records'][0]['id']}/status/0", admin, label="PUT /user/{id}/status/{status}")

# ---------- ai ----------
call("POST", "/ai/chat", admin, {"message": "SKU001 还有多少库存？", "history": []}, label="POST /ai/chat", timeout=60)

# ---------- logout ----------
call("POST", "/auth/logout", admin, label="POST /auth/logout")

print(f"{'接口':<52} {'HTTP':<6} {'code':<6} msg")
for r in results:
    if len(r) == 4:
        print(f"{r[0]:<52} {str(r[1]):<6} {str(r[2]):<6} {r[3]}")
    else:
        print(f"{r[0]:<52} {str(r[1]):<6} -      {r[2][:60]}")
print("TOTAL CALLS:", len(results))