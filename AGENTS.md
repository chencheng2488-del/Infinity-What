# Agent notes

## Windows file links

This repository is developed on Windows; paths often contain spaces.

- When linking a local file in an assistant reply, write the Windows absolute path **without** a leading slash before the drive letter, and wrap the destination in angle brackets.
  - Correct: `[INDEX.md](<D:/JavaYY/InfWh Transplant/docs/INDEX.md>)`
  - Wrong: `[INDEX.md](</D:/JavaYY/InfWh Transplant/docs/INDEX.md>)`
- The extra leading slash turns `D:/...` into `/D:/...`. DSH's native document preview passes that to Windows path resolution, which produces `D:\D:\...` and reports that the file does not exist.
- The same rule applies to links written into documentation. Do not add `/` before a Windows drive letter.

## 文件分类、清理与源码保护

- 动手前先给文件分类：源码、构建配置、资源/文档、测试证据、临时产物。`src/`、`build.gradle*`、`settings.gradle*`、`gradle/`、`gradlew*`、正式文档与资源是源码/项目文件，不得当垃圾删。
- 临时产物包括：`*.err`、`*.log`、`*.pyc`、`__pycache__/`、`run-client/`、`run-server/`、`run/`、测试世界、截图缓存、下载/解压残留、个人环境路径与代理设置等。不要把它们提交进分支；发现已跟踪的临时文件要清理，并在需要时补 `.gitignore`。
- 不要用从仓库根或版本目录出发的危险通配清理；删除前逐项确认路径和来源。若有疑问，先停下说明，不拿“清理”当理由删源码、资源或历史验证证据。
- 删除后对比 Git 变更：确认只有预期的临时文件被删，`src/`、构建配置和资源没有少；再构建/验证并记录结果。
- **误删源码时立即停下一切操作，不要继续生成、提交或推送，也不要覆盖工作树。** 先说明删了什么，从正确的远端版本分支或提交恢复/回滚，逐项核对源码数量、哈希和构建结果；恢复完成并经维护者确认前不再继续开发。
