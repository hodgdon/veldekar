# Git Commit & PR Title Conventions

All commit subjects and Pull Request titles in Veldekar follow **[Gitmoji](https://gitmoji.dev/)**:

1. **Format:**
   - `<emoji> <Imperative summary>` using **raw Unicode emojis** (never `:shortcodes:` like `:sparkles:`).
   - Example: `📝 2026-12-06`, `🍱 Add Freeburg local map SVG`, `✨ Add spell search filter`.
   - Keep commits focused on a single intention so one emoji fits cleanly.
2. **Strict Local Enforcement:**
   - `.githooks/commit-msg` (`scripts/check_commit_msg.py`) strictly requires a leading official Gitmoji Unicode emoji followed by a space and non-empty summary (exempting `Merge `, `Revert `, `fixup! `, `squash! `, and `amend! `).
   - Installed via `./gradlew :site:installGitHooks` (`core.hooksPath=.githooks`). Emergency bypass: `git commit --no-verify`.
3. **Veldekar Top 10 Gitmojis:**

| Emoji | Shortcode | When to Use in Veldekar |
| :---: | :--- | :--- |
| 🍱 | `:bento:` | Standalone assets: maps, GeoJSON tweaks, tiles, flags, SVGs, AI art, GIFs, memes, `images.json` |
| ✨ | `:sparkles:` | New features: pages, map layers/controls, UI interactions, Gradle codegen features |
| 📝 | `:memo:` | Session log entries (`log.json`, `log-ai.json`), lore (`history.json`, `gods.json`, `guilds.json`), docs (`AGENTS.md`, `README.md`) |
| ♻️ | `:recycle:` | Structural refactors in Kotlin composables or `build-logic` without changing rendered behavior |
| 💄 | `:lipstick:` | UI and style changes: `SiteTheme.kt`, `AppStyles.kt`, dark mode, layout/responsive tweaks |
| 🔧 | `:wrench:` | Tooling and repo config: `.github/renovate.json`, `detekt.yml`, `.idea/`, `config/svgo-*.mjs`, `.githooks/` |
| 🐛 | `:bug:` | Bug fixes: map coordinate bugs, broken links, codegen edge cases, Detekt/build fixes |
| 🔥 | `:fire:` | Removing dead code, obsolete scripts, or unused assets (e.g., after `:site:analyzeSiteReachability`) |
| ⬆️ | `:arrow_up:` | Upgrading dependencies (`gradle/libs.versions.toml`, Leaflet, 5e SRD, Gradle wrapper) |
| ✏️ | `:pencil2:` | Typos and canonical spelling sweeps (`canonical_spellings.csv`, `check_spellings.py`, macrons) |

4. **Session Logs vs. Assets Boundary (`📝` vs. `🍱`):**
   - Use **`📝`** whenever a commit's primary purpose is publishing a session log or lore update, even when it bundles that session's media/artwork (`log.json` + session SVGs/WebPs/AI art).
   - Use **`🍱`** for standalone artwork, map updates, flags, tiles, or media cleanups.
5. **Other Handy Official Gitmojis:**
   - `🎉` initial commit, `🚚` move/rename files (`kebab-case` renames), `👷` CI workflows (`.github/workflows/`), `💥` breaking/major changes, `🔒️` security fixes, `📌` pin dependencies, `⬇️` downgrade/rollback dependencies, `⚡️` performance/LCP/tile optimization, `✅` unit tests, `♿️` accessibility.
6. **Pull Requests & Renovate:**
   - Merge PRs using **Squash and merge** with the PR title (starting with a gitmoji) as the squashed commit subject.
   - For PR descriptions, comments, and reviews authored by an AI agent, also follow [`.agents/rules/github-posts.md`](github-posts.md) (agent self-identification + work-safe joke).
   - Renovate (`.github/renovate.json`) automatically prefixes PR titles and commits: `⬆️` for standard updates, `💥` for major updates, `👷` for GitHub Actions/runners, `🔒️` for vulnerability alerts, `📌` for pins, and `⬇️` for rollbacks.
