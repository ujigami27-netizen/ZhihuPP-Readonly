#!/usr/bin/env bash
set -euo pipefail

# 知乎Peace 上游同步辅助脚本（本地只读合并检查，不会自动推送远程）
UPSTREAM_URL="${UPSTREAM_URL:-https://github.com/zly2006/zhihu-plus-plus.git}"
UPSTREAM_BRANCH="${UPSTREAM_BRANCH:-master}"

if ! git remote get-url upstream >/dev/null 2>&1; then
  git remote add upstream "$UPSTREAM_URL"
fi

echo "==> Fetching upstream ($UPSTREAM_URL $UPSTREAM_BRANCH)..."
git fetch upstream "$UPSTREAM_BRANCH" --tags

echo "==> Incoming commits from upstream/$UPSTREAM_BRANCH:"
git log --oneline HEAD.."upstream/$UPSTREAM_BRANCH" | head -n 30

echo ""
echo "==> To merge upstream cleanly:"
echo "    git merge --no-ff upstream/$UPSTREAM_BRANCH"
echo "    ./gradlew :shared-core:jvmTest :shared-domain:jvmTest :shared-updater:jvmTest"
echo "    ./gradlew :app:assembleLiteRelease -PzhihuAndroidVariant=lite"
