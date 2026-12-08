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
