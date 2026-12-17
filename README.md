# YunaNexus Core · 芸枢

# Nacos 配置指南
> 以开发者实际使用的版本 `3.3.1` 为准, 如需选择其它高/低版本请自行处理差异
>
> Windows下当前为本地开发配置，后续会随项目开发进度变更为生产/测试环境配置
>
> Linux后续直接提供生产/测试环境配置，不提供开发配置

## Windows系统：
### 1. 下载Nacos Server
> https://github.com/alibaba/nacos/releases/tag/3.3.1

### 2. 编辑配置文件
> {放置Nacos的路径}\nacos\conf\application.properties

```properties
# 开启鉴权
nacos.core.auth.enabled=true
# 48 字节 Base64 Token 密钥(由PowerShell随机生成)
nacos.plugin.auth.nacos.token.secret.key=<本机生成的 Base64 密钥>
# 服务端节点间通信的 Identity Key 与 Value
nacos.core.auth.server.identity.key=serverIdentity
nacos.core.auth.server.identity.value=<本机生成的节点身份值>
```

### 3. 启动nacos
在 `nacos` 文件夹的 `bin` 目录下的终端中使用带单机启动参数的启动命令
```bash
# 进入目标位置
cd {放置Nacos的路径}\nacos\bin

# 启动
.\startup.cmd -m standalone
```

### 4. 在页面进行配置
> 进入 http://127.0.0.1:8080 进行配置，首次进入会提示创建密码

创建命名空间：
|命名空间名称|命名空间ID|命名空间描述|
|---|---|---|
|YunaNexus Local|`yuna-nexus-local`|本地开发环境命名空间|
|YunaNexus Test|`yuna-nexus-test`|测试环境命名空间|

### 5. 编辑 Sentinel 配置
> 进入 `配置管理/配置列表` 页面进行配置，注意命名空间选择 `yuna-nexus-local`

TODO：此部分内容待完善


### 附表
```powershell
# 两次输出依次替换上方配置对应的 Token 密钥和节点身份值
$tokenBytes = New-Object byte[] 48
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($tokenBytes)
[Convert]::ToBase64String($tokenBytes)


$rng.Dispose()
[Guid]::NewGuid().ToString("N")

```

## Linux系统
```bash
待完善
```



# 业务错误码规范
```text
    A    BB    CCC
    │    │      └── 模块内部业务序号（000～999）
    │    └───────── 模块编号（00～99）
    └────────────── 编号批次（1～9）

- A：从 1 开始顺延，无实际含义
- B：用于标识模块，从 00 开始顺延（预留 5X 以上用于作为对应 X 模块 C 编号不足补充用途）
- C：用于标识每个模块内的独立错误，从 000 开始顺延至 999
```
