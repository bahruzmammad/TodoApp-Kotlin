(function () {
  const config = window.INKNOTE_CONFIG || {};

  // Dismiss smooth loading screen
  window.addEventListener("load", function () {
    const loader = document.getElementById("page-loader");
    if (loader) {
      setTimeout(function () {
        loader.classList.add("hidden");
      }, 280);
    }
  });

  // Wire configurable links
  const playLinks = ["play-store-nav-btn", "play-store-hero-btn"];
  playLinks.forEach(function (id) {
    const el = document.getElementById(id);
    if (el && config.PLAY_STORE_URL) {
      el.href = config.PLAY_STORE_URL;
    }
  });

  const githubLinks = ["github-hero-btn", "github-footer-link"];
  githubLinks.forEach(function (id) {
    const el = document.getElementById(id);
    if (el && config.GITHUB_REPO_URL) {
      el.href = config.GITHUB_REPO_URL;
    }
  });

  // Theme toggle
  const root = document.documentElement;
  const themeBtn = document.getElementById("theme-toggle");
  const savedTheme = localStorage.getItem("inknote-theme");
  if (savedTheme === "dark") {
    root.setAttribute("data-theme", "dark");
    if (themeBtn) themeBtn.textContent = "☀️";
  }

  if (themeBtn) {
    themeBtn.addEventListener("click", function () {
      const isDark = root.getAttribute("data-theme") === "dark";
      const next = isDark ? "light" : "dark";
      root.setAttribute("data-theme", next);
      localStorage.setItem("inknote-theme", next);
      themeBtn.textContent = isDark ? "🌙" : "☀️";
    });
  }

  // Interactive Screenshot Tabs
  const tabs = document.querySelectorAll(".shot-tab");
  const galleryImg = document.getElementById("gallery-image");
  const heroImg = document.getElementById("hero-active-shot");
  const galleryCaption = document.getElementById("gallery-caption");

  tabs.forEach(function (tab) {
    tab.addEventListener("click", function () {
      tabs.forEach(function (t) {
        t.classList.remove("active");
      });
      tab.classList.add("active");
      const src = tab.getAttribute("data-shot");
      const caption = tab.getAttribute("data-caption");
      if (galleryImg && src) galleryImg.src = src;
      if (heroImg && src && src.includes("home-")) heroImg.src = src;
      if (galleryCaption && caption) galleryCaption.textContent = caption;
    });
  });

  // Optional live backend health check
  const statusPill = document.getElementById("backend-status-pill");
  if (statusPill) {
    const baseUrl = (config.BACKEND_URL || "").trim().replace(/\/+$/, "");
    if (!baseUrl) {
      statusPill.textContent = "Offline-First Ready";
    } else {
      fetch(baseUrl + "/api/health")
        .then(function (res) {
          if (!res.ok) throw new Error("HTTP " + res.status);
          return res.json();
        })
        .then(function (data) {
          statusPill.textContent = data.status === "ok" ? "API: Online" : "API: Ready";
        })
        .catch(function () {
          statusPill.textContent = "API: Offline";
        });
    }
  }

  // Scroll reveal animations
  const reveals = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window) {
    const observer = new IntersectionObserver(
      function (entries) {
        entries.forEach(function (entry) {
          if (entry.isIntersecting) {
            entry.target.classList.add("visible");
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.12 }
    );
    reveals.forEach(function (el) {
      observer.observe(el);
    });
  } else {
    reveals.forEach(function (el) {
      el.classList.add("visible");
    });
  }
})();
