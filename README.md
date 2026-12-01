# 通知存档 NotiVault

把指定 App 的通知（标题 / 正文 / 来源应用 / 应用图标 / 时间）自动存到本机，可搜索、可导出 CSV。

## 为什么不是 LSPosed 模块

抓「全机通知」在 Android 上不需要 root，也不需要 Hook。系统提供了
`NotificationListenerService`（系统设置里的「通知使用权」），它会把所有应用发出的
通知原样投递给监听者，字段完整（标题、正文、大文本、子文本、时间、key、类别）。
LSPosed 方案要针对每个 App 去 Hook `NotificationManager.notify()`，兼容性差、
新装应用还要适配，所以这里用官方机制 —— 效果更好，且不用 root。

如果手机已 root，本应用照样能装、能用，只是不需要 root 权限。

## 安装

1. 安装 `app-debug.apk`（允许「安装未知来源应用」）。
2. 打开应用 → 顶部黄色提示条点「去开启」→ 在「通知使用权 / 通知访问」里勾选「通知存档」。
3. 右上角菜单 →「选择应用」→ 勾选要记录通知的 App（可搜索、可分页全选）。
4. 之后目标 App 弹出通知，就会自动出现在列表里。

部分国产 ROM（MIUI / ColorOS / EMUI）需要额外把本应用加入「自启动」「后台运行白名单」，
否则监听服务可能被系统回收。

## 功能

- 应用级开关：只记录勾选的应用，其他一律丢弃
- 完整时间：列表和详情都显示 `yyyy-MM-dd HH:mm:ss`，跨年也不会混淆（数据库存的是毫秒时间戳）
- 通知去重：同一条通知反复刷新（如进度、倒计时）只更新时间，不重复入库
- 自动跳过常驻通知（前台服务、播放器控制），避免刷屏
- 图标落盘：每个应用只存一份 PNG（`files/icons/`），列表秒开
- 搜索：按标题 / 正文 / 应用名 / 包名，**搜索时不限条数**，几年前的记录也能翻到
- 详情：点卡片看完整内容，一键复制
- 导出：菜单「导出 CSV」，带 UTF-8 BOM，Excel 直接打开不乱码

## 数据位置

- 数据库：`/data/data/com.notivault.app/databases/notivault.db`
- 图标：`/data/data/com.notivault.app/files/icons/`

卸载应用会一并删除。需要长期留存请定期导出 CSV。

## 自己编译

```
gradle :app:assembleDebug
```

或推到 GitHub，`.github/workflows/build.yml` 会自动构建并在 Actions 页面提供
`notivault-debug-apk` 产物下载。
