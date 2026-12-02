# 构建 OhMyTransfer

在仓库根目录，用 JDK 21 或更新版本和 Maven 构建。

```bash
mvn clean package
```

安装 `target/OhMyTransfer-1.0.0.jar`。只跑测试用 `mvn test`。

构建输出 Java 21 字节码，编译接口是 Paper 1.21.7 的登录 Cookie API。Java 运行时以所用服务端要求为准。构建成功不会替代对端配置或客户端兼容性检查。[pom.xml](../pom.xml) · [双服部署](setup.md)
