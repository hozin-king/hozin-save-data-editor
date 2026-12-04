// Server update Save Data Editor — Cloudflare Worker.
// Menyimpan APK rilis di R2 dan melayani unduhan berkunci
// SHA-256 APK itu sendiri, sesuai skema yang diminta user:
//
//   GET  /app-update/<APP_TOKEN>/latest
//          -> 302 ke /app-update/<APP_TOKEN>/<sha256>/SaveDataEditor-v<versi>.apk
//   GET  /app-update/<APP_TOKEN>/<sha256>/<namafile>
//          -> file APK dari R2 (kunci objek R2 = sha256)
//   POST /app-update/upload   (Authorization: Bearer <UPLOAD_TOKEN>)
//          header X-Version-Name, X-Version-Code; body = APK mentah.
//          Worker menghitung SHA-256 body, menyimpan ke R2,
//          dan menulis penunjuk latest.json.
//
// Binding yang dibutuhkan: R2 bucket sebagai APK_BUCKET.
// Secret: APP_TOKEN (token di URL aplikasi), UPLOAD_TOKEN
// (token unggah CI). Panduan pasangnya disimpan
// terpisah di luar repo.

function hex(buffer) {
  return [...new Uint8Array(buffer)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const parts = url.pathname.split("/").filter(Boolean);
    if (parts[0] !== "app-update") return new Response("not found", { status: 404 });

    // --- Unggah dari CI ---
    if (parts[1] === "upload" && request.method === "POST") {
      const auth = request.headers.get("Authorization") || "";
      if (auth !== `Bearer ${env.UPLOAD_TOKEN}`) {
        return new Response("unauthorized", { status: 401 });
      }
      const versionName = request.headers.get("X-Version-Name");
      const versionCode = parseInt(request.headers.get("X-Version-Code") || "0", 10);
      if (!versionName) return new Response("missing X-Version-Name", { status: 400 });
      const body = await request.arrayBuffer();
      if (body.byteLength === 0) return new Response("empty body", { status: 400 });
      const sha = hex(await crypto.subtle.digest("SHA-256", body));
      const fileName = `SaveDataEditor-v${versionName}.apk`;
      await env.APK_BUCKET.put(sha, body, {
        customMetadata: { versionName, versionCode: String(versionCode), fileName },
      });
      const latest = { versionName, versionCode, sha256: sha, fileName };
      await env.APK_BUCKET.put("latest.json", JSON.stringify(latest), {
        httpMetadata: { contentType: "application/json" },
      });
      return Response.json({
        ok: true,
        url: `/app-update/${env.APP_TOKEN}/${sha}/${fileName}`,
        latest,
      });
    }

    // --- Sisi aplikasi: token wajib cocok ---
    if (!env.APP_TOKEN || parts[1] !== env.APP_TOKEN) {
      return new Response("not found", { status: 404 });
    }

    if (parts[2] === "latest" && request.method === "GET") {
      const obj = await env.APK_BUCKET.get("latest.json");
      if (!obj) return new Response("no release yet", { status: 404 });
      const latest = await obj.json();
      return Response.redirect(
        `${url.origin}/app-update/${env.APP_TOKEN}/${latest.sha256}/${latest.fileName}`,
        302,
      );
    }

    if (/^[0-9a-f]{64}$/.test(parts[2] || "") && request.method === "GET") {
      const obj = await env.APK_BUCKET.get(parts[2]);
      if (!obj) return new Response("not found", { status: 404 });
      const headers = new Headers();
      headers.set("Content-Type", "application/vnd.android.package-archive");
      headers.set("Content-Length", String(obj.size));
      headers.set("Content-Disposition", `attachment; filename="${parts[3] || "SaveDataEditor.apk"}"`);
      return new Response(obj.body, { headers });
    }

    return new Response("not found", { status: 404 });
  },
};
