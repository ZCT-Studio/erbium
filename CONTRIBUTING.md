# Contributing / 贡献指南

Thank you for contributing to Erbium.
感谢你为 Erbium 作出贡献。

## Before Contributing / 贡献前须知

- Search existing Issues and Pull Requests to avoid duplicate work.  
  检查已有 Issue 和 Pull Request，避免重复工作。
- Discuss major architectural changes and new features in an Issue before implementation.  
  重大架构调整及新功能应在实现前通过 Issue 讨论。
- Report security vulnerabilities privately according to [SECURITY.md](SECURITY.md).  
  安全漏洞须按照 [SECURITY.md](SECURITY.md) 私密报告。

## Development Guidelines / 开发规范

- Follow existing architecture, coding conventions and module boundaries.  
  遵循现有架构、代码风格及模块边界。
- Avoid unrelated changes, unnecessary dependencies and excessive abstractions.  
  避免无关修改、不必要的依赖及过度抽象。
- Write comments where they clarify design decisions, non-obvious behavior or compatibility constraints.  
  注释应着重解释设计意图、不直观的行为及兼容性限制。
- Consider supported Minecraft versions, mod loaders, server platforms and third-party integrations.  
  考虑受支持的 Minecraft 版本、模组加载器、服务端平台及第三方兼容性。
- Update relevant documentation and configuration descriptions when behavior changes.  
  行为发生变化时，同步更新相关文档及配置说明。

## Input, Compatibility and Security / 输入、兼容性与安全

Correct input handling, configuration integrity, compatibility and user control are core requirements.

正确的输入处理、配置完整性、兼容性及用户控制权是核心要求。

- Changes to input dispatch, gestures, conflict resolution or profile switching must consider input ordering, held keys and state resets.  
  涉及输入分发、触发方式、冲突处理或档案切换的修改，必须考虑输入顺序、按键持续状态及状态重置。
- Preserve original keybinding configurations and avoid unintended modifications to vanilla or third-party settings.  
  保留原有按键配置，避免意外修改原版或第三方配置。
- Changes affecting profile storage, configuration formats or public APIs must consider backward compatibility. Incompatible changes must be documented and discussed before merging.  
  涉及档案存储、配置格式或公共 API 的修改，必须考虑向后兼容性。不兼容的修改须在合并前明确说明并讨论。
- Server-provided bindings and actions must respect user consent and authorization.  
  服务端下发的按键绑定及操作必须遵循用户确认与授权机制。

## AI-Assisted Contributions / AI 辅助贡献

AI-assisted development is permitted. Contributors remain responsible for all submitted changes.

允许使用 AI 辅助开发，但贡献者须对所有提交内容负责。

- AI-generated or substantially AI-assisted commits must include corresponding `Co-authored-by` trailers identifying the AI tools involved.  
  由 AI 生成或实质性参与开发的提交，必须包含对应的 `Co-authored-by` 提交尾注。
- Use the official co-author identity provided by the tool or provider where available. Do not fabricate identities or impersonate others.  
  若工具或提供方提供官方共同作者身份，应使用该身份。不得伪造身份或冒充他人。
- Include separate trailers for each AI tool that substantially contributes to a commit.  
  多个 AI 工具实质性参与同一提交时，应分别添加共同作者尾注。
- If no official co-author identity is available, disclose the tool, its involvement and the reason a trailer cannot be provided in the PR description.  
  若无可用官方共同作者身份，须在 PR 描述中披露工具、参与范围及无法提供尾注的原因。
- Consultation or review alone does not require co-author attribution.  
  仅提供咨询或审查意见不强制要求共同作者署名。
- Review and understand AI-generated changes before submission.  
  提交前必须审查并理解 AI 生成的修改。
- Fabricated test results, nonexistent references and unverified compatibility claims are prohibited.  
  禁止伪造测试结果、引用不存在的资料或作出未经验证的兼容性声明。
- Do not expose credentials, private data or confidential information to AI services without authorization.  
  未经授权，不得向 AI 服务提供凭据、隐私数据或机密信息。

Commit trailer format / 提交尾注格式：

```text
Co-authored-by: AI Tool Name <provider-designated-email>
```

## Testing / 测试要求

- Run relevant builds and tests before submitting a PR.  
  提交 PR 前应运行相关构建及测试。
- Clearly distinguish completed tests from untested scenarios.  
  明确区分已完成测试与尚未验证的场景。
- Provide reproduction steps and regression tests for bug fixes where practical.  
  在可行情况下，为缺陷修复提供复现步骤及回归测试。
- Distinguish compilation, isolated tests and actual in-game verification.  
  明确区分编译验证、隔离测试及游戏内实际验证。

## Changelog / 更新日志

User-facing changes must include appropriate bilingual changelog fragments named after the corresponding PR number.

面向用户的改动必须按照对应 PR 编号提供适当的双语更新日志片段。

Follow [CHANGELOG.README.md](CHANGELOG.README.md), including the scope markers for mod, Bukkit plugin and shared API changes. Internal refactoring, build configuration and documentation-only changes do not require changelog entries.

遵循 [CHANGELOG.README.md](CHANGELOG.README.md)，包括本体、Bukkit 插件及公共 API 的范围标记。纯内部重构、构建配置及文档整理无需记录更新日志。

## Pull Requests / 合并请求

Describe the purpose, actual changes, related Issues (if applicable), compatibility and security impacts, validation results, known limitations and substantial AI involvement (if applicable).

说明修改目的、实际变更、相关 Issue（如有）、兼容性及安全影响、验证结果、已知限制和 AI 实质性参与情况（如有）。

### Clarity and Conciseness / 清晰与精炼

- PR titles and descriptions must be concise, clear, human-readable and focused on actual changes.  
  PR 标题及描述必须简洁、清晰、易于阅读，并聚焦实际修改。
- Excessively verbose AI-generated PR descriptions are prohibited. Avoid redundant summaries, generic statements, unnecessary background and repetitive explanations.  
  禁止冗长、堆砌式的 AI 生成 PR 描述。避免重复总结、空泛表述、不必要的背景及反复解释。
- Contributors must review and edit AI-generated descriptions before submission.  
  贡献者必须在提交前审阅并精简 AI 生成的描述。
- Include necessary technical details, risks and validation results. Conciseness must not come at the expense of important information.  
  保留必要的技术细节、风险及验证结果。精炼不意味着省略重要信息。

Maintainers are not obligated to extract meaningful information from excessively verbose AI-generated text and may require unclear or excessively verbose PRs to be rewritten before review.

维护者没有义务从冗长的 AI 生成文本中提取有效信息，并有权要求表述不清或过于冗长的 PR 在审查前重写。

Maintainers may request additional changes, documentation or tests before merging.

维护者有权在合并前要求补充修改、文档或测试。

## Licensing / 许可证

By contributing, you confirm that you have the necessary rights to submit the content under the Mozilla Public License 2.0 (MPL-2.0), unless otherwise specified for the affected files. AI-assisted contributions are subject to the same requirements.

提交贡献即表示你确认拥有必要的权利，可按照 Mozilla Public License 2.0（MPL-2.0）许可提交相关内容，受影响文件另有明确规定的除外。AI 辅助贡献遵循相同的许可要求。
