#!/usr/bin/env bash
# 本地开发环境：优先使用本机安装的 JDK 21 / Node 22 / Maven 3.9（会话级切换，不修改系统默认版本）。
# 若本机不存在这些目录，则回退到当前 PATH 中的版本（需自行安装 JDK 21+、Node 22+、Maven 3.9+）。
LOCAL_JDK="/Users/yinzejiong/software/jdk-21/Contents/Home"
LOCAL_NODE="/Users/yinzejiong/software/node-22/bin"
LOCAL_MAVEN="/Users/yinzejiong/software/maven-3.9/bin"

if [ -x "$LOCAL_JDK/bin/java" ]; then
  export JAVA_HOME="$LOCAL_JDK"
  export PATH="$JAVA_HOME/bin:$PATH"
fi
if [ -d "$LOCAL_NODE" ]; then
  export PATH="$LOCAL_NODE:$PATH"
fi
if [ -d "$LOCAL_MAVEN" ]; then
  export PATH="$LOCAL_MAVEN:$PATH"
fi
