# Git 命令速查表

## Git 基本命令说明

### 1. 仓库初始化与配置

#### 初始化新仓库
```bash
git init
```
- 在当前目录创建一个新的Git仓库

#### 配置用户信息
```bash
git config --global user.name "Your Name"
git config --global user.email "your.email@example.com"
```
- 设置全局Git用户信息，用于提交记录

### 2. 基本操作

#### 查看仓库状态
```bash
git status
```
- 显示当前仓库的状态，包括已修改、已暂存和未跟踪的文件

#### 添加文件到暂存区
```bash
git add <file>      # 添加指定文件
git add .           # 添加所有文件
```
- 将文件添加到Git的暂存区，准备提交

#### 提交更改
```bash
git commit -m "Commit message"
```
- 提交暂存区的更改，生成一个新的提交记录

#### 查看提交历史
```bash
git log
git log --oneline    # 简洁格式显示
```
- 查看仓库的提交历史

### 3. 分支操作

#### 查看分支
```bash
git branch
```
- 显示当前所有分支，当前分支前有 `*` 标记

#### 创建分支
```bash
git branch <branch-name>
```
- 创建一个新的分支

#### 切换分支
```bash
git checkout <branch-name>
```
- 切换到指定的分支

#### 创建并切换分支
```bash
git checkout -b <branch-name>
```
- 同时创建并切换到新分支

#### 合并分支
```bash
git merge <branch-name>
```
- 将指定分支的更改合并到当前分支

### 4. 远程仓库操作

#### 添加远程仓库
```bash
git remote add origin <remote-url>
```
- 添加一个远程仓库，通常命名为 `origin`

#### 查看远程仓库
```bash
git remote -v
```
- 显示所有远程仓库及其URL

#### 拉取远程更改
```bash
git pull origin <branch-name>
```
- 从远程仓库拉取更改并合并到当前分支

#### 推送更改到远程
```bash
git push origin <branch-name>
```
- 将当前分支的更改推送到远程仓库

#### 推送新分支到远程
```bash
git push -u origin <branch-name>
```
- 将新分支推送到远程仓库并设置上游跟踪

### 5. 撤销操作

#### 撤销工作区更改
```bash
git checkout -- <file>
```
- 撤销对指定文件的修改，恢复到上次提交的状态

#### 撤销暂存区更改
```bash
git reset HEAD <file>
```
- 将指定文件从暂存区移除，但保留工作区的更改

#### 撤销提交
```bash
git reset --soft HEAD~1    # 撤销最近一次提交，保留更改
git reset --hard HEAD~1    # 撤销最近一次提交，丢弃所有更改
```
- 撤销最近的提交，`--soft` 保留更改，`--hard` 丢弃更改

### 6. 标签操作

#### 创建标签
```bash
git tag <tag-name>
```
- 为当前提交创建一个标签

#### 查看标签
```bash
git tag
```
- 显示所有标签

#### 推送标签到远程
```bash
git push origin <tag-name>
git push origin --tags    # 推送所有标签
```
- 将标签推送到远程仓库

### 7. 其他常用命令

#### 查看文件差异
```bash
git diff
git diff --cached    # 查看暂存区与上次提交的差异
```
- 显示文件的修改内容

#### 查看分支图
```bash
git log --graph --oneline
```
- 以图形化方式显示分支和提交历史

#### 清理未跟踪文件
```bash
git clean -f
git clean -fd    # 同时清理目录
```
- 清理工作区中未跟踪的文件

## Git 命令表格

| 命令类别 | 命令 | 描述 | 使用场景 |
|---------|------|------|--------|
| **仓库初始化** | `git init` | 在当前目录创建新的Git仓库 | 开始一个新项目时 |
| **用户配置** | `git config --global user.name "Your Name"` | 设置全局用户名 | 首次使用Git时 |
| | `git config --global user.email "your.email@example.com"` | 设置全局邮箱 | 首次使用Git时 |
| **基本操作** | `git status` | 查看仓库状态 | 日常开发中检查文件状态 |
| | `git add <file>` | 添加指定文件到暂存区 | 修改文件后准备提交 |
| | `git add .` | 添加所有文件到暂存区 | 批量添加多个文件 |
| | `git commit -m "Commit message"` | 提交暂存区的更改 | 完成一个功能或修复后 |
| | `git log` | 查看提交历史 | 查看项目的开发历史 |
| | `git log --oneline` | 简洁显示提交历史 | 快速浏览提交记录 |
| **分支操作** | `git branch` | 查看所有分支 | 了解当前分支情况 |
| | `git branch <branch-name>` | 创建新分支 | 开发新功能或修复bug时 |
| | `git checkout <branch-name>` | 切换到指定分支 | 在不同分支间切换工作 |
| | `git checkout -b <branch-name>` | 创建并切换到新分支 | 快速开始新功能开发 |
| | `git merge <branch-name>` | 合并指定分支到当前分支 | 完成功能开发后合并代码 |
| **远程仓库** | `git remote add origin <remote-url>` | 添加远程仓库 | 首次关联远程仓库时 |
| | `git remote -v` | 查看远程仓库信息 | 检查远程仓库配置 |
| | `git pull origin <branch-name>` | 拉取远程更改 | 同步远程仓库的最新代码 |
| | `git push origin <branch-name>` | 推送更改到远程 | 分享本地代码到远程仓库 |
| | `git push -u origin <branch-name>` | 推送新分支并设置跟踪 | 首次推送新分支时 |
| **撤销操作** | `git checkout -- <file>` | 撤销工作区更改 | 放弃对文件的修改 |
| | `git reset HEAD <file>` | 撤销暂存区更改 | 从暂存区移除文件 |
| | `git reset --soft HEAD~1` | 撤销最近一次提交，保留更改 | 修正提交信息或重新组织提交 |
| | `git reset --hard HEAD~1` | 撤销最近一次提交，丢弃更改 | 彻底放弃最近的更改 |
| **标签操作** | `git tag <tag-name>` | 为当前提交创建标签 | 标记重要的版本或里程碑 |
| | `git tag` | 查看所有标签 | 了解项目的版本标记 |
| | `git push origin <tag-name>` | 推送标签到远程 | 分享版本标签到远程仓库 |
| | `git push origin --tags` | 推送所有标签到远程 | 批量推送所有标签 |
| **其他常用** | `git diff` | 查看文件差异 | 检查修改内容 |
| | `git diff --cached` | 查看暂存区与上次提交的差异 | 检查将要提交的更改 |
| | `git log --graph --oneline` | 以图形化方式显示分支和提交历史 | 了解分支合并情况 |
| | `git clean -f` | 清理未跟踪文件 | 移除不需要的临时文件 |
| | `git clean -fd` | 清理未跟踪文件和目录 | 彻底清理工作区 |