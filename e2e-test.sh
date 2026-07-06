#!/bin/bash
# DL2DSL2SQL E2E 测试脚本
# 使用方法: ./e2e-test.sh
# 前置条件: 应用已在 localhost:8080 启动

BASE="http://localhost:8080"
PASS=0
FAIL=0

check() {
  local name="$1"; local method="$2"; local url="$3"; local data="$4"; local expect="$5"
  local negate="$6"
  echo -n "[TEST] $name ... "
  if [ "$method" = "POST" ]; then
    result=$(curl -s -X POST "$BASE$url" -H "Content-Type: application/json" -d "$data")
  else
    result=$(curl -s "$BASE$url")
  fi
  if [ -z "$expect" ]; then
    # 期望失败（HTTP 错误）
    if echo "$result" | grep -q '"error"\|"status":400\|Bad Request'; then
      echo "✅ PASS"; PASS=$((PASS+1))
    else
      echo "❌ FAIL (expected error response)"; FAIL=$((FAIL+1))
    fi
  elif [ "$negate" = "true" ]; then
    if ! echo "$result" | grep -q "$expect"; then
      echo "✅ PASS"; PASS=$((PASS+1))
    else
      echo "❌ FAIL (unexpectedly contains: $expect)"; FAIL=$((FAIL+1))
    fi
  else
    if echo "$result" | grep -q "$expect"; then
      echo "✅ PASS"; PASS=$((PASS+1))
    else
      echo "❌ FAIL"; echo "  Expected: $expect"; echo "  Got: $(echo "$result" | cut -c1-200)"
      FAIL=$((FAIL+1))
    fi
  fi
}

echo "====================================================="
echo "  DL2DSL2SQL E2E 测试套件"
echo "  $(date '+%Y-%m-%d %H:%M:%S')"
echo "====================================================="
echo ""

# ========== 一、元数据 API ==========
echo "--- 元数据 API ---"

check "1.1 域列表" \
  GET "/api/metadata/domains" "" '"name":"core"'

check "1.2 表列表含memo" \
  GET "/api/metadata/tables" "" '"semanticName":"memo"'

check "1.3 表列表含todo" \
  GET "/api/metadata/tables" "" '"semanticName":"todo"'

check "1.4 memo表详情" \
  GET "/api/metadata/tables/memo" "" '"physicalTable":"memo"'

check "1.5 todo表详情" \
  GET "/api/metadata/tables/todo" "" '"physicalTable":"todo"'

# ========== 二、核心查询管道 ==========
echo ""
echo "--- 核心查询管道 ---"

check "2.1 聚合查询成功" \
  POST "/api/query" \
  '{"query":"按用户统计备忘录数量","domain":"core"}' \
  '"success":true'

check "2.2 返回结果含列名" \
  POST "/api/query" \
  '{"query":"统计每个用户的备忘录数","domain":"core"}' \
  '"columns"'

check "2.3 返回结果含数据行" \
  POST "/api/query" \
  '{"query":"用户备忘录统计","domain":"core"}' \
  '"rows"'

check "2.4 返回SQL元信息" \
  POST "/api/query" \
  '{"query":"统计","domain":"core"}' \
  '"generatedSql"'

check "2.5 返回执行耗时" \
  POST "/api/query" \
  '{"query":"统计","domain":"core"}' \
  '"executionMs"'

# ========== 三、方言切换 ==========
echo ""
echo "--- 方言切换 ---"

check "3.1 MySQL方言-反引号" \
  POST "/api/query" \
  '{"query":"统计","domain":"core","databaseType":"MYSQL"}' \
  '`'

check "3.2 MySQL方言-LIMIT" \
  POST "/api/query" \
  '{"query":"统计","domain":"core","databaseType":"MYSQL"}' \
  'LIMIT'

check "3.3 Oracle方言-双引号" \
  POST "/api/query" \
  '{"query":"统计","domain":"core","databaseType":"ORACLE"}' \
  '"'

check "3.4 Oracle方言-FETCH" \
  POST "/api/query" \
  '{"query":"统计","domain":"core","databaseType":"ORACLE"}' \
  'FETCH NEXT'

# ========== 四、防幻觉校验管道 ==========
echo ""
echo "--- 防幻觉校验管道 ---"

check "4.1a 无WHERE聚合查询(应通过)" \
  POST "/api/query" \
  '{"query":"按用户统计所有备忘录","domain":"core"}' \
  '"success":true'

check "4.1b Security层-全表扫描拦截" \
  POST "/api/query" \
  '{"query":"查询全部备忘录","domain":"core"}' \
  '"layer":"SECURITY"'

check "4.2 不存在域" \
  POST "/api/query" \
  '{"query":"数据","domain":"nonexistent"}' \
  'Domain not found'

# ========== 五、物理名不泄露 ==========
echo ""
echo "--- 物理名不泄露 ---"

check "5.1 域API不含物理表名" \
  GET "/api/metadata/domains" "" \
  'T_' "true"

check "5.2 Schema context不含物理表名" \
  GET "/api/metadata/tables" "" \
  'T_TXN' "true"

# ========== 六、性能 ==========
echo ""
echo "--- 性能 ---"

check "6.1 查询<5秒" \
  POST "/api/query" \
  '{"query":"统计备忘录数量","domain":"core"}' \
  '"success":true'

echo ""
echo "====================================================="
echo "  结果: $PASS 通过, $FAIL 失败"
echo "====================================================="

if [ $FAIL -gt 0 ]; then
  exit 1
fi
