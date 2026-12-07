package com.veldekar.buildlogic.audit

internal val DISCORD_PREVIEW_CSS = """
    :root {
      --page-bg: #1e1f22;
      --panel-bg: #2b2d31;
      --panel-border: #3f4147;
      --text-primary: #f2f3f5;
      --text-muted: #b5bac1;
      --pill-bg: #383a40;
      --pill-active: #5865f2;
      --discord-canvas: #313338;
      --discord-embed: #2b2d31;
      --discord-link: #00a8fc;
      --discord-text: #dbdee1;
      --discord-site: #b5bac1;
      --discord-default-bar: #4e5058;
      --discord-msg-link: #00a8fc;
      --error: #f23f43;
      --warning: #f0b232;
      --notice: #5865f2;
      --clean: #23a55a;
    }
    html[data-discord-theme="light"] {
      --discord-canvas: #ffffff;
      --discord-embed: #f2f3f5;
      --discord-link: #006ce7;
      --discord-text: #313338;
      --discord-site: #4e5058;
      --discord-default-bar: #e3e5e8;
      --discord-msg-link: #006ce7;
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
      background: var(--page-bg);
      color: var(--text-primary);
      line-height: 1.45;
    }
    header.topbar {
      position: sticky;
      top: 0;
      z-index: 50;
      background: rgba(30, 31, 34, 0.96);
      backdrop-filter: blur(8px);
      border-bottom: 1px solid var(--panel-border);
      padding: 14px 20px;
    }
    .header-row {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
    }
    .title-group h1 {
      margin: 0;
      font-size: 18px;
      font-weight: 700;
      display: flex;
      align-items: center;
      gap: 8px;
    }
    .mode-badge {
      font-size: 11px;
      font-weight: 700;
      padding: 2px 8px;
      border-radius: 999px;
      background: var(--pill-bg);
      color: #fff;
      letter-spacing: 0.04em;
    }
    .mode-badge.live { background: #23a55a; }
    .mode-badge.static { background: #5865f2; }
    .subtitle {
      margin: 3px 0 0;
      font-size: 12px;
      color: var(--text-muted);
    }
    .kpi-strip {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }
    .kpi {
      background: var(--panel-bg);
      border: 1px solid var(--panel-border);
      border-radius: 8px;
      padding: 6px 10px;
      min-width: 78px;
      text-align: center;
    }
    .kpi .num {
      display: block;
      font-size: 16px;
      font-weight: 700;
    }
    .kpi .lbl {
      display: block;
      font-size: 11px;
      color: var(--text-muted);
    }
    .kpi.err .num { color: var(--error); }
    .kpi.warn .num { color: var(--warning); }
    .kpi.note .num { color: #8ea1ff; }
    .kpi.ok .num { color: var(--clean); }
    .toolbar {
      margin-top: 12px;
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 10px;
    }
    .search-box {
      flex: 1 1 240px;
      min-width: 200px;
      padding: 7px 12px;
      border-radius: 6px;
      border: 1px solid var(--panel-border);
      background: var(--panel-bg);
      color: var(--text-primary);
      font-size: 13px;
    }
    .pill-group {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
      align-items: center;
    }
    .pill {
      border: 1px solid var(--panel-border);
      background: var(--pill-bg);
      color: var(--text-primary);
      border-radius: 999px;
      padding: 5px 11px;
      font-size: 12px;
      font-weight: 600;
      cursor: pointer;
    }
    .pill.active {
      background: var(--pill-active);
      border-color: var(--pill-active);
      color: #fff;
    }
    select.ctrl-select, button.ctrl-btn {
      background: var(--panel-bg);
      color: var(--text-primary);
      border: 1px solid var(--panel-border);
      border-radius: 6px;
      padding: 6px 10px;
      font-size: 12px;
      cursor: pointer;
    }
    .accent-picker {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 12px;
      color: var(--text-muted);
    }
    .accent-picker input[type="color"] {
      width: 28px;
      height: 28px;
      padding: 0;
      border: 1px solid var(--panel-border);
      border-radius: 4px;
      background: transparent;
      cursor: pointer;
    }
    main {
      padding: 18px 20px 48px;
    }
    .results-meta {
      font-size: 12px;
      color: var(--text-muted);
      margin-bottom: 12px;
    }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(430px, 1fr));
      gap: 16px;
    }
    @media (max-width: 520px) {
      .grid { grid-template-columns: 1fr; }
    }
    .card-shell {
      background: var(--panel-bg);
      border: 1px solid var(--panel-border);
      border-radius: 10px;
      overflow: hidden;
      display: flex;
      flex-direction: column;
    }
    .card-shell.sev-error { border-color: rgba(242, 63, 67, 0.7); }
    .card-shell.sev-warning { border-color: rgba(240, 178, 50, 0.65); }
    .card-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
      padding: 9px 12px;
      border-bottom: 1px solid var(--panel-border);
      font-size: 12px;
    }
    .route-link {
      font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
      font-weight: 700;
      color: #fff;
      text-decoration: none;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    .route-link:hover { text-decoration: underline; }
    .badges {
      display: flex;
      flex-wrap: wrap;
      gap: 4px;
      flex-shrink: 0;
    }
    .badge {
      font-size: 10px;
      font-weight: 700;
      padding: 2px 6px;
      border-radius: 4px;
      background: var(--pill-bg);
      color: var(--text-primary);
    }
    .badge.ok { background: rgba(35, 165, 90, 0.22); color: #57f287; }
    .badge.err { background: rgba(242, 63, 67, 0.25); color: #ff8a8c; }
    .badge.warn { background: rgba(240, 178, 50, 0.25); color: #ffd166; }
    .badge.note { background: rgba(88, 101, 242, 0.25); color: #b6c0ff; }
    .discord-stage {
      background: var(--discord-canvas);
      padding: 12px 14px 14px;
      flex: 1;
    }
    .discord-msg-url {
      font-size: 13px;
      color: var(--discord-msg-link);
      margin-bottom: 6px;
      word-break: break-all;
    }
    .discord-embed {
      background: var(--discord-embed);
      border-left: 4px solid var(--discord-default-bar);
      border-radius: 4px;
      padding: 10px 14px 12px 12px;
      max-width: 432px;
      display: grid;
      gap: 6px;
    }
    .discord-embed.compact {
      grid-template-columns: 1fr 80px;
      align-items: start;
      gap: 12px;
    }
    .discord-embed-main {
      display: flex;
      flex-direction: column;
      gap: 5px;
      min-width: 0;
    }
    .discord-site {
      font-size: 12px;
      color: var(--discord-site);
    }
    .discord-title {
      font-size: 15px;
      font-weight: 600;
      color: var(--discord-link);
      text-decoration: none;
      word-break: break-word;
    }
    .discord-title:hover { text-decoration: underline; }
    .discord-desc {
      font-size: 13px;
      color: var(--discord-text);
      word-break: break-word;
    }
    .discord-image-wrap {
      margin-top: 6px;
      border-radius: 4px;
      overflow: hidden;
      background: rgba(0, 0, 0, 0.2);
    }
    .discord-image-wrap img {
      display: block;
      width: 100%;
      max-height: 240px;
      object-fit: cover;
    }
    .discord-thumb {
      width: 80px;
      height: 80px;
      border-radius: 4px;
      object-fit: cover;
    }
    .discord-image-missing {
      padding: 18px 12px;
      text-align: center;
      font-size: 12px;
      color: #ff8a8c;
      border: 1px dashed rgba(242, 63, 67, 0.7);
      border-radius: 4px;
    }
    .card-footer {
      padding: 8px 12px;
      border-top: 1px solid var(--panel-border);
      font-size: 11px;
      color: var(--text-muted);
    }
    .issue-list {
      display: flex;
      flex-wrap: wrap;
      gap: 4px;
      margin-bottom: 6px;
    }
    details summary {
      cursor: pointer;
      color: var(--text-primary);
      font-weight: 600;
    }
    .meta-table {
      width: 100%;
      margin-top: 8px;
      border-collapse: collapse;
      font-size: 11px;
    }
    .meta-table th, .meta-table td {
      text-align: left;
      padding: 3px 6px;
      border-top: 1px solid var(--panel-border);
      vertical-align: top;
      word-break: break-word;
    }
    .meta-table th {
      width: 135px;
      color: var(--text-muted);
      font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
    }
    .issue-detail-list {
      margin: 6px 0 0;
      padding-left: 16px;
    }
""".trimIndent()

internal val DISCORD_PREVIEW_JS = """
    (function () {
      const report = JSON.parse(document.getElementById("og-audit-data").textContent);
      const state = {
        query: "",
        category: "ALL",
        severity: "ALL",
        sort: "route",
        accentMode: "page",
        customColor: "#3C83EF",
        discordTheme: "dark"
      };

      const el = (tag, className, text) => {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined && text !== null) node.textContent = text;
        return node;
      };

      const modeBadge = document.getElementById("mode-badge");
      modeBadge.textContent = report.mode;
      modeBadge.classList.add(report.mode === "LIVE" ? "live" : "static");

      const subtitleParts = [report.siteUrl, "Generated " + report.generatedAtUtc];
      if (report.userAgent) subtitleParts.push("UA: " + report.userAgent);
      if (report.summary.avgLatencyMs !== null && report.summary.avgLatencyMs !== undefined) {
        subtitleParts.push("Avg latency: " + report.summary.avgLatencyMs + " ms");
      }
      document.getElementById("subtitle").textContent = subtitleParts.join(" · ");

      const kpiData = [
        ["Total", report.summary.totalPages, ""],
        ["Errors", report.summary.errorPages, "err"],
        ["Warnings", report.summary.warningPages, "warn"],
        ["Notices", report.summary.noticePages, "note"],
        ["Clean", report.summary.cleanPages, "ok"]
      ];
      const kpiStrip = document.getElementById("kpi-strip");
      kpiData.forEach(([label, val, cls]) => {
        const box = el("div", "kpi " + cls);
        box.appendChild(el("span", "num", String(val)));
        box.appendChild(el("span", "lbl", label));
        kpiStrip.appendChild(box);
      });

      const pageWorstSev = (page) => {
        if (page.issues.some((i) => i.severity === "ERROR")) return "ERROR";
        if (page.issues.some((i) => i.severity === "WARNING")) return "WARNING";
        if (page.issues.some((i) => i.severity === "NOTICE")) return "NOTICE";
        return "CLEAN";
      };

      const sevRank = { ERROR: 0, WARNING: 1, NOTICE: 2, CLEAN: 3 };

      const catOptions = [
        ["ALL", "All (" + report.summary.totalPages + ")"],
        ["CORE", "Core (" + (report.summary.byCategory.CORE || 0) + ")"],
        ["SESSION", "Sessions (" + (report.summary.byCategory.SESSION || 0) + ")"],
        ["SPELL", "Spells (" + (report.summary.byCategory.SPELL || 0) + ")"]
      ];
      const sevOptions = [
        ["ALL", "All Statuses"],
        ["ERROR", "Errors (" + report.summary.errorPages + ")"],
        ["WARNING", "Warnings (" + report.summary.warningPages + ")"],
        ["NOTICE", "Notices (" + report.summary.noticePages + ")"],
        ["CLEAN", "Clean (" + report.summary.cleanPages + ")"]
      ];

      const renderPills = (containerId, options, key) => {
        const container = document.getElementById(containerId);
        container.replaceChildren();
        options.forEach(([value, label]) => {
          const btn = el("button", "pill" + (state[key] === value ? " active" : ""), label);
          btn.type = "button";
          btn.addEventListener("click", () => {
            state[key] = value;
            renderPills(containerId, options, key);
            renderGrid();
          });
          container.appendChild(btn);
        });
      };

      const formatBytes = (bytes) => {
        if (bytes === null || bytes === undefined) return "";
        if (bytes < 1024) return bytes + " B";
        return (bytes / 1024).toFixed(1) + " KB";
      };

      const resolveStripeColor = (page) => {
        if (state.accentMode === "none") return null;
        if (state.accentMode === "custom") return state.customColor;
        if (state.accentMode !== "page") return state.accentMode;
        return page.metadata.themeColor || null;
      };

      const buildCard = (page) => {
        const worst = pageWorstSev(page);
        const shell = el("article", "card-shell sev-" + worst.toLowerCase());

        const header = el("div", "card-header");
        const routeLink = el("a", "route-link", page.route);
        routeLink.href = page.canonicalUrl;
        routeLink.target = "_blank";
        routeLink.rel = "noopener";
        header.appendChild(routeLink);

        const badges = el("div", "badges");
        badges.appendChild(el("span", "badge", page.category));
        if (page.httpTrace) {
          const st = page.httpTrace.finalStatus;
          const stCls = st === 200 && !page.httpTrace.error ? "ok" : "err";
          badges.appendChild(el("span", "badge " + stCls, st ? "HTTP " + st : "ERR"));
          if (page.httpTrace.redirectChain.length > 0) {
            badges.appendChild(el("span", "badge warn", page.httpTrace.redirectChain.length + " redir"));
          }
        }
        if (page.imageAudit && page.imageAudit.sizeBytes !== null && page.imageAudit.sizeBytes !== undefined) {
          const dims = page.imageAudit.actualWidth && page.imageAudit.actualHeight
            ? " " + page.imageAudit.actualWidth + "x" + page.imageAudit.actualHeight
            : "";
          badges.appendChild(el("span", "badge", formatBytes(page.imageAudit.sizeBytes) + dims));
        }
        const errCnt = page.issues.filter((i) => i.severity === "ERROR").length;
        const warnCnt = page.issues.filter((i) => i.severity === "WARNING").length;
        const noteCnt = page.issues.filter((i) => i.severity === "NOTICE").length;
        if (errCnt > 0) badges.appendChild(el("span", "badge err", errCnt + " err"));
        if (warnCnt > 0) badges.appendChild(el("span", "badge warn", warnCnt + " warn"));
        if (noteCnt > 0) badges.appendChild(el("span", "badge note", noteCnt + " note"));
        if (errCnt === 0 && warnCnt === 0 && noteCnt === 0) badges.appendChild(el("span", "badge ok", "CLEAN"));
        header.appendChild(badges);
        shell.appendChild(header);

        const stage = el("div", "discord-stage");
        stage.appendChild(el("div", "discord-msg-url", page.canonicalUrl));

        const isLarge = page.metadata.twitterCard === "summary_large_image";
        const embed = el("div", "discord-embed" + (isLarge ? "" : " compact"));
        const stripe = resolveStripeColor(page);
        if (stripe) embed.style.borderLeftColor = stripe;

        const main = el("div", "discord-embed-main");
        if (page.metadata.ogSiteName) {
          main.appendChild(el("div", "discord-site", page.metadata.ogSiteName));
        }
        const titleLink = el("a", "discord-title", page.metadata.ogTitle || page.metadata.pageTitle || "(missing og:title)");
        titleLink.href = page.metadata.ogUrl || page.canonicalUrl;
        titleLink.target = "_blank";
        titleLink.rel = "noopener";
        main.appendChild(titleLink);
        main.appendChild(el("div", "discord-desc", page.metadata.ogDescription || "(missing og:description)"));

        const imgSrc = page.imageAudit ? page.imageAudit.previewSrc : null;
        if (isLarge) {
          const imgWrap = el("div", "discord-image-wrap");
          if (imgSrc) {
            const img = document.createElement("img");
            img.loading = "lazy";
            img.src = imgSrc;
            img.alt = page.metadata.ogImageAlt || "";
            img.addEventListener("error", () => {
              imgWrap.replaceChildren(el("div", "discord-image-missing", "Failed to load image: " + imgSrc));
            });
            imgWrap.appendChild(img);
          } else {
            imgWrap.appendChild(el("div", "discord-image-missing", "Missing or unreachable image"));
          }
          main.appendChild(imgWrap);
        }
        embed.appendChild(main);

        if (!isLarge && imgSrc) {
          const thumb = document.createElement("img");
          thumb.className = "discord-thumb";
          thumb.loading = "lazy";
          thumb.src = imgSrc;
          thumb.alt = page.metadata.ogImageAlt || "";
          embed.appendChild(thumb);
        }

        stage.appendChild(embed);
        shell.appendChild(stage);

        const footer = el("div", "card-footer");
        if (page.issues.length > 0) {
          const issueList = el("div", "issue-list");
          page.issues.forEach((issue) => {
            const cls = issue.severity === "ERROR" ? "err" : (issue.severity === "WARNING" ? "warn" : "note");
            const pill = el("span", "badge " + cls, issue.code);
            pill.title = issue.message;
            issueList.appendChild(pill);
          });
          footer.appendChild(issueList);
        }

        const details = document.createElement("details");
        const summary = el("summary", "", "Inspect meta tags (" + formatBytes(page.metadata.headEndByteOffset) + " </head> offset)");
        details.appendChild(summary);

        if (page.issues.length > 0) {
          const ul = el("ul", "issue-detail-list");
          page.issues.forEach((issue) => {
            ul.appendChild(el("li", "", "[" + issue.severity + "] " + issue.code + ": " + issue.message));
          });
          details.appendChild(ul);
        }

        const rows = [
          ["og:title", page.metadata.ogTitle],
          ["og:description", page.metadata.ogDescription],
          ["og:url", page.metadata.ogUrl],
          ["og:image", page.metadata.ogImage],
          ["og:image:dims", (page.metadata.ogImageWidth || "?") + " x " + (page.metadata.ogImageHeight || "?")],
          ["og:image:alt", page.metadata.ogImageAlt],
          ["twitter:card", page.metadata.twitterCard],
          ["twitter:image:alt", page.metadata.twitterImageAlt],
          ["theme-color", page.metadata.themeColor],
          ["source", page.sourceLabel]
        ];
        if (page.httpTrace && page.httpTrace.redirectChain.length > 0) {
          rows.push(["redirects", page.httpTrace.redirectChain.join(" | ")]);
        }
        const table = el("table", "meta-table");
        rows.forEach(([k, v]) => {
          const tr = document.createElement("tr");
          tr.appendChild(el("th", "", k));
          tr.appendChild(el("td", "", v || "(missing)"));
          table.appendChild(tr);
        });
        details.appendChild(table);
        footer.appendChild(details);
        shell.appendChild(footer);

        return shell;
      };

      const renderGrid = () => {
        const q = state.query.trim().toLowerCase();
        let filtered = report.pages.filter((page) => {
          if (state.category !== "ALL" && page.category !== state.category) return false;
          if (state.severity !== "ALL" && pageWorstSev(page) !== state.severity) return false;
          if (!q) return true;
          const hay = [
            page.route,
            page.metadata.ogTitle,
            page.metadata.ogDescription,
            page.metadata.ogImage,
            page.metadata.ogImageAlt,
            ...page.issues.map((i) => i.code + " " + i.message)
          ].filter(Boolean).join(" ").toLowerCase();
          return hay.includes(q);
        });

        filtered = filtered.slice().sort((a, b) => {
          if (state.sort === "severity") {
            const d = sevRank[pageWorstSev(a)] - sevRank[pageWorstSev(b)];
            return d !== 0 ? d : a.route.localeCompare(b.route);
          }
          if (state.sort === "sessions-desc") {
            if (a.category === "SESSION" && b.category !== "SESSION") return -1;
            if (a.category !== "SESSION" && b.category === "SESSION") return 1;
            return b.route.localeCompare(a.route);
          }
          if (state.sort === "image-size") {
            const sa = (a.imageAudit && a.imageAudit.sizeBytes) || -1;
            const sb = (b.imageAudit && b.imageAudit.sizeBytes) || -1;
            return sb - sa;
          }
          return a.route.localeCompare(b.route);
        });

        document.getElementById("results-meta").textContent =
          "Showing " + filtered.length + " of " + report.pages.length + " pages";

        const grid = document.getElementById("grid");
        const frag = document.createDocumentFragment();
        filtered.forEach((page) => frag.appendChild(buildCard(page)));
        grid.replaceChildren(frag);
      };

      document.getElementById("search").addEventListener("input", (e) => {
        state.query = e.target.value;
        renderGrid();
      });
      document.getElementById("sort-select").addEventListener("change", (e) => {
        state.sort = e.target.value;
        renderGrid();
      });
      const accentPreset = document.getElementById("accent-preset");
      const accentInput = document.getElementById("accent-color-input");
      accentPreset.addEventListener("change", (e) => {
        state.accentMode = e.target.value;
        if (state.accentMode.startsWith("#")) accentInput.value = state.accentMode;
        renderGrid();
      });
      accentInput.addEventListener("input", (e) => {
        state.customColor = e.target.value;
        state.accentMode = "custom";
        accentPreset.value = "custom";
        renderGrid();
      });
      const themeToggle = document.getElementById("theme-toggle");
      themeToggle.addEventListener("click", () => {
        state.discordTheme = state.discordTheme === "dark" ? "light" : "dark";
        document.documentElement.setAttribute("data-discord-theme", state.discordTheme);
        themeToggle.textContent = "Discord: " + (state.discordTheme === "dark" ? "Dark" : "Light");
      });

      renderPills("cat-pills", catOptions, "category");
      renderPills("sev-pills", sevOptions, "severity");
      renderGrid();
    })();
""".trimIndent()
