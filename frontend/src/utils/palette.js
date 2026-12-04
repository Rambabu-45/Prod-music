import { api } from "../api/client";

function rgbToHex(r, g, b) {
  return (
    "#" +
    [r, g, b]
      .map((x) => Math.max(0, Math.min(255, Math.round(x))).toString(16).padStart(2, "0"))
      .join("")
  );
}

function colorSaturation(r, g, b) {
  const max = Math.max(r, g, b);
  const min = Math.min(r, g, b);
  return max === 0 ? 0 : (max - min) / max;
}

/**
 * Sample dominant vibrant colors from album art via the CORS-safe artwork proxy
 * and update CSS variables for the Liquid Glass ambient mesh.
 */
export async function applyArtworkPalette(artworkUrl) {
  if (!artworkUrl) return;
  try {
    const img = new Image();
    img.crossOrigin = "anonymous";
    const proxied = api.artworkProxyUrl(artworkUrl);
    await new Promise((resolve, reject) => {
      img.onload = resolve;
      img.onerror = reject;
      img.src = proxied;
    });

    const canvas = document.createElement("canvas");
    const size = 24;
    canvas.width = size;
    canvas.height = size;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;
    ctx.drawImage(img, 0, 0, size, size);
    const { data } = ctx.getImageData(0, 0, size, size);

    const buckets = [];
    for (let i = 0; i < data.length; i += 4) {
      const r = data[i];
      const g = data[i + 1];
      const b = data[i + 2];
      const lum = (r + g + b) / 3;
      if (lum < 28 || lum > 235) continue;
      const sat = colorSaturation(r, g, b);
      buckets.push({ r, g, b, score: sat * 2 + (1 - Math.abs(lum - 128) / 128) });
    }

    if (buckets.length < 3) return;
    buckets.sort((a, b) => b.score - a.score);

    const pickDistinct = (candidates) => {
      const chosen = [candidates[0]];
      for (const c of candidates) {
        if (chosen.length >= 3) break;
        const farEnough = chosen.every(
          (p) => Math.hypot(p.r - c.r, p.g - c.g, p.b - c.b) > 62
        );
        if (farEnough) chosen.push(c);
      }
      while (chosen.length < 3) {
        chosen.push(candidates[Math.min(chosen.length * 6, candidates.length - 1)]);
      }
      return chosen;
    };

    const [c1, c2, c3] = pickDistinct(buckets);
    const root = document.documentElement;
    root.style.setProperty("--dyn-1", rgbToHex(c1.r, c1.g, c1.b));
    root.style.setProperty("--dyn-2", rgbToHex(c2.r, c2.g, c2.b));
    root.style.setProperty("--dyn-3", rgbToHex(c3.r, c3.g, c3.b));
  } catch {
    // Keep existing palette if image fails
  }
}
