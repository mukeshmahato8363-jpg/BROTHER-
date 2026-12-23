package com.example.engine

import com.example.model.AssetType
import com.example.model.ProjectFile
import java.util.Base64
import java.util.UUID

/**
 * Generates a realistic, interactive multi-file sample website (HTML, CSS with @import,
 * JS interactivity, inline SVG logo, and PNG artwork) so users can test the complete
 * upload -> analyze -> bundle -> live preview -> copy -> download workflow immediately.
 */
object SampleWebsiteFactory {

    // Small valid 1x1 gradient-tinted PNG fallback plus rich SVG hero graphics
    private const val SAMPLE_PNG_BASE64 =
        "iVBORw0KGgoAAAANSUhEUgAAAEAAAABACAIAAAAlC+aJAAAACXBIWXMAAAsTAAALEwEAmpwYAAAA" +
        "bklEQVR4nO3QsQ2AMAwDQW4i/f9l2oQ2qQokpE323L9H846u6zqvq+u6rus6r6vruq7ruq7ruq7r" +
        "uq7ruq7ruq7ruq7ruq7ruq7ruq7ruq7ruq7ruq7ruq7ruq7ruq7ruq7ruq7ruq7ruq7ruq77B2zZ" +
        "An0V2eW5AAAAAElFTkSuQmCC"

    fun createSampleProject(): List<ProjectFile> {
        val html = """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>NovaPulse Studio — Sample Site</title>
  <link rel="icon" href="images/logo.svg" type="image/svg+xml" />
  <link rel="stylesheet" href="css/styles.css" />
</head>
<body>
  <header class="topbar">
    <div class="brand">
      <img src="images/logo.svg" alt="NovaPulse logo" class="logo" width="34" height="34" />
      <span>NovaPulse</span>
    </div>
    <nav class="nav-links" id="navLinks">
      <a href="#features">Features</a>
      <a href="#metrics">Metrics</a>
      <a href="#contact">Contact</a>
    </nav>
    <button class="menu-btn" id="menuBtn" type="button" aria-label="Toggle Menu">☰</button>
  </header>

  <main>
    <section class="hero">
      <div class="pill">Bundled Live Demo</div>
      <h1>Ship faster with a <span class="gradient-text">single standalone file</span></h1>
      <p class="subtitle">
        Every stylesheet, script, SVG icon, and image below was merged automatically into one portable HTML document.
      </p>
      <div class="hero-actions">
        <button class="btn primary" id="boostBtn" type="button">Run Speed Check</button>
        <button class="btn ghost" id="themeBtn" type="button">Toggle Glow</button>
      </div>
      <div class="status-banner" id="statusBanner" aria-live="polite">
        Interactive JS ready — tap a button above.
      </div>
    </section>

    <section class="cards" id="features">
      <article class="card">
        <img src="images/pixel-banner.png" alt="Gradient pixel art" class="card-thumb" width="40" height="40" />
        <h3>Zero Broken Links</h3>
        <p>Local CSS, JS, and images are converted directly into inline tags and Base64 data URLs.</p>
      </article>
      <article class="card">
        <div class="badge-icon">⚡</div>
        <h3>Responsive Grid</h3>
        <p>Switch between Desktop, Tablet, and Mobile viewports in Preview to test fluid layouts.</p>
      </article>
      <article class="card">
        <div class="badge-icon">🎨</div>
        <h3>Preserved Motion</h3>
        <p>CSS transitions, custom properties, and JavaScript state handlers stay completely intact.</p>
      </article>
    </section>

    <section class="stats" id="metrics">
      <div class="stat">
        <span class="stat-val" id="counterVal">1</span>
        <span class="stat-lbl">Output HTML File</span>
      </div>
      <div class="stat">
        <span class="stat-val">100%</span>
        <span class="stat-lbl">Offline Ready</span>
      </div>
      <div class="stat">
        <span class="stat-val">0</span>
        <span class="stat-lbl">External Builds</span>
      </div>
    </section>

    <section class="contact-card" id="contact">
      <h2>Test Interactive Form</h2>
      <form id="demoForm">
        <input type="email" id="emailInput" placeholder="developer@example.com" required />
        <button class="btn primary" type="submit">Send Ping</button>
      </form>
      <p id="formFeedback" class="form-feedback"></p>
    </section>
  </main>

  <footer>
    <p>Sample multi-file site packaged cleanly for offline preview &amp; export.</p>
  </footer>

  <script src="js/app.js" defer></script>
</body>
</html>
        """.trimIndent()

        val themeCss = """
:root {
  --bg: #0b0d1a;
  --panel: rgba(24, 28, 52, 0.78);
  --border: rgba(139, 92, 246, 0.28);
  --text: #f1f5f9;
  --muted: #9aa7c7;
  --violet: #8b5cf6;
  --cyan: #38bdf8;
  --emerald: #34d399;
}

body.glow-mode {
  background: radial-gradient(circle at top right, #1e1548, #080b18 55%, #062135);
}
        """.trimIndent()

        val mainCss = """
@import url("theme.css");

/* Core Layout Styles */
* {
  box-sizing: border-box;
  margin: 0;
  padding: 0;
}

body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  background: linear-gradient(145deg, #090b16 0%, #12152b 55%, #0c172b 100%);
  color: var(--text);
  min-height: 100vh;
  line-height: 1.55;
  padding: 16px;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  max-width: 960px;
  margin: 0 auto 24px;
  padding: 12px 18px;
  background: var(--panel);
  border: 1px solid var(--border);
  border-radius: 16px;
  backdrop-filter: blur(12px);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 700;
  font-size: 1.05rem;
}

.nav-links {
  display: flex;
  gap: 18px;
}

.nav-links a {
  color: var(--muted);
  text-decoration: none;
  font-size: 0.9rem;
  transition: color 0.2s ease;
}

.nav-links a:hover {
  color: var(--cyan);
}

.menu-btn {
  display: none;
  background: transparent;
  border: 1px solid var(--border);
  color: var(--text);
  border-radius: 10px;
  padding: 6px 10px;
  font-size: 1rem;
  cursor: pointer;
}

main {
  max-width: 960px;
  margin: 0 auto;
}

.hero {
  text-align: center;
  padding: 36px 20px;
  border-radius: 22px;
  background: linear-gradient(160deg, rgba(139,92,246,0.16), rgba(56,189,248,0.08));
  border: 1px solid var(--border);
  margin-bottom: 22px;
}

.pill {
  display: inline-block;
  padding: 5px 12px;
  border-radius: 999px;
  background: rgba(139,92,246,0.22);
  color: #ddd6fe;
  font-size: 0.75rem;
  font-weight: 600;
  margin-bottom: 14px;
}

.hero h1 {
  font-size: clamp(1.6rem, 4vw, 2.5rem);
  line-height: 1.18;
  margin-bottom: 12px;
}

.gradient-text {
  background: linear-gradient(90deg, #a78bfa, #38bdf8);
  -webkit-background-clip: text;
  color: transparent;
}

.subtitle {
  max-width: 580px;
  margin: 0 auto 22px;
  color: var(--muted);
  font-size: 0.96rem;
}

.hero-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
  flex-wrap: wrap;
}

.btn {
  padding: 11px 20px;
  border-radius: 12px;
  font-weight: 600;
  font-size: 0.9rem;
  border: none;
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.2s ease;
}

.btn:active {
  transform: scale(0.97);
}

.btn.primary {
  background: linear-gradient(90deg, var(--violet), var(--cyan));
  color: #fff;
  box-shadow: 0 8px 24px rgba(99,102,241,0.32);
}

.btn.ghost {
  background: rgba(255,255,255,0.06);
  color: var(--text);
  border: 1px solid var(--border);
}

.status-banner {
  margin-top: 18px;
  font-size: 0.85rem;
  color: var(--emerald);
  min-height: 20px;
}

.cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 14px;
  margin-bottom: 22px;
}

.card {
  padding: 18px;
  border-radius: 18px;
  background: var(--panel);
  border: 1px solid rgba(255,255,255,0.08);
}

.card-thumb {
  border-radius: 10px;
  margin-bottom: 10px;
  object-fit: cover;
}

.badge-icon {
  font-size: 1.5rem;
  margin-bottom: 8px;
}

.card h3 {
  font-size: 1.02rem;
  margin-bottom: 6px;
}

.card p {
  font-size: 0.88rem;
  color: var(--muted);
}

.stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-bottom: 22px;
}

.stat {
  text-align: center;
  padding: 16px 10px;
  border-radius: 16px;
  background: var(--panel);
  border: 1px solid rgba(255,255,255,0.08);
}

.stat-val {
  display: block;
  font-size: 1.55rem;
  font-weight: 800;
  color: var(--cyan);
}

.stat-lbl {
  font-size: 0.78rem;
  color: var(--muted);
}

.contact-card {
  padding: 20px;
  border-radius: 18px;
  background: var(--panel);
  border: 1px solid var(--border);
  text-align: center;
  margin-bottom: 20px;
}

.contact-card h2 {
  font-size: 1.15rem;
  margin-bottom: 12px;
}

#demoForm {
  display: flex;
  gap: 10px;
  justify-content: center;
  flex-wrap: wrap;
}

#demoForm input {
  padding: 10px 14px;
  border-radius: 10px;
  border: 1px solid var(--border);
  background: rgba(10, 12, 24, 0.9);
  color: var(--text);
  min-width: 220px;
}

.form-feedback {
  margin-top: 10px;
  font-size: 0.86rem;
  color: var(--emerald);
}

/* Unused selector example for testing Remove Unused CSS */
.unused-legacy-widget {
  display: none;
  color: magenta;
}

footer {
  text-align: center;
  color: var(--muted);
  font-size: 0.8rem;
  padding: 10px 0 24px;
}

@media (max-width: 600px) {
  .nav-links {
    display: none;
    flex-direction: column;
    position: absolute;
    right: 24px;
    top: 72px;
    background: #14182d;
    border: 1px solid var(--border);
    padding: 12px 18px;
    border-radius: 12px;
  }
  .nav-links.open {
    display: flex;
  }
  .menu-btn {
    display: block;
  }
  .stats {
    grid-template-columns: 1fr;
  }
}
        """.trimIndent()

        val js = """
// Interactive sample website behavior
document.addEventListener("DOMContentLoaded", () => {
  const menuBtn = document.getElementById("menuBtn");
  const navLinks = document.getElementById("navLinks");
  const boostBtn = document.getElementById("boostBtn");
  const themeBtn = document.getElementById("themeBtn");
  const statusBanner = document.getElementById("statusBanner");
  const form = document.getElementById("demoForm");
  const emailInput = document.getElementById("emailInput");
  const formFeedback = document.getElementById("formFeedback");

  let clicks = 0;

  if (menuBtn && navLinks) {
    menuBtn.addEventListener("click", () => {
      navLinks.classList.toggle("open");
    });
  }

  if (boostBtn && statusBanner) {
    boostBtn.addEventListener("click", () => {
      clicks += 1;
      const ms = (1.2 + (clicks % 3) * 0.4).toFixed(1);
      statusBanner.textContent = "Check #" + clicks + ": Zero external local requests — loaded in " + ms + " ms!";
    });
  }

  if (themeBtn) {
    themeBtn.addEventListener("click", () => {
      document.body.classList.toggle("glow-mode");
    });
  }

  if (form && emailInput && formFeedback) {
    form.addEventListener("submit", (event) => {
      event.preventDefault();
      formFeedback.textContent = "Ping verified locally for " + emailInput.value + "!";
      emailInput.value = "";
    });
  }
});
        """.trimIndent()

        val logoSvg = """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="34" height="34">
  <defs>
    <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="#8b5cf6"/>
      <stop offset="100%" stop-color="#38bdf8"/>
    </linearGradient>
  </defs>
  <rect width="64" height="64" rx="16" fill="url(#g)"/>
  <path d="M24 22L14 32l10 10M40 22l10 10-10 10M35 18l-6 28" fill="none" stroke="#ffffff" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>
</svg>
        """.trimIndent()

        val pngBytes = Base64.getDecoder().decode(SAMPLE_PNG_BASE64)

        return listOf(
            ProjectFile(
                id = UUID.randomUUID().toString(),
                name = "index.html",
                path = "index.html",
                bytes = html.toByteArray(Charsets.UTF_8),
                mimeType = "text/html",
                type = AssetType.HTML
            ),
            ProjectFile(
                id = UUID.randomUUID().toString(),
                name = "styles.css",
                path = "css/styles.css",
                bytes = mainCss.toByteArray(Charsets.UTF_8),
                mimeType = "text/css",
                type = AssetType.CSS
            ),
            ProjectFile(
                id = UUID.randomUUID().toString(),
                name = "theme.css",
                path = "css/theme.css",
                bytes = themeCss.toByteArray(Charsets.UTF_8),
                mimeType = "text/css",
                type = AssetType.CSS
            ),
            ProjectFile(
                id = UUID.randomUUID().toString(),
                name = "app.js",
                path = "js/app.js",
                bytes = js.toByteArray(Charsets.UTF_8),
                mimeType = "application/javascript",
                type = AssetType.JS
            ),
            ProjectFile(
                id = UUID.randomUUID().toString(),
                name = "logo.svg",
                path = "images/logo.svg",
                bytes = logoSvg.toByteArray(Charsets.UTF_8),
                mimeType = "image/svg+xml",
                type = AssetType.SVG
            ),
            ProjectFile(
                id = UUID.randomUUID().toString(),
                name = "pixel-banner.png",
                path = "images/pixel-banner.png",
                bytes = pngBytes,
                mimeType = "image/png",
                type = AssetType.IMAGE
            ),
        )
    }
}
