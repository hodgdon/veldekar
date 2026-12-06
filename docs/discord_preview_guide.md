# Guide: Testing Discord Link Previews

This guide explains how to verify your session recap links to ensure they look perfect when shared on Discord.

---

## Method 1: The Public Previewer (Verified)

Since official debugger links change frequently, the most reliable public tool is **OpenGraph.xyz**.

*   **URL:** [https://www.opengraph.xyz/](https://www.opengraph.xyz/)
*   **How to use:** Paste your live `veldekar.com` URL. It shows a specific **Discord** mockup so you can see exactly how the title and large image will appear.
*   **Note:** Your changes must be deployed/pushed to the web for this tool to see them.

---

## Method 2: The "Ghost Server" (Best for Discord-Specific Behavior)

Creating a private Discord server is the ultimate way to test because it uses the actual Discord app.

1.  **Setup:** In Discord, click the **`+`** (Add a Server) > **Create My Own**. Name it "Dev Lab".
2.  **Test:** Paste your link in `#general`.
3.  **Bust the Cache:** If Discord shows an old image, add `?123` to the end of your URL (e.g., `https://veldekar.com/log/session?v=2`). This forces a fresh crawl.

---

## Method 3: Local Development Preview (No Deployment Needed)

Use this safe browser snippet to verify your tags while the site is still running on `localhost:8080`.

1.  On your local page, press **F12** > **Console**.
2.  Paste this and hit Enter:

```javascript
(function() {
    const getMeta = (prop) => document.querySelector(`meta[property="${prop}"], meta[name="${prop}"]`)?.content || 'Not found';
    console.table({
        "Title": getMeta('og:title'),
        "Description": getMeta('og:description'),
        "Site Name": getMeta('og:site_name'),
        "Image URL": getMeta('og:image'),
        "Card Type": getMeta('twitter:card')
    });
})();
```
**Verification:** If "Card Type" is `summary_large_image`, you are good to go!
