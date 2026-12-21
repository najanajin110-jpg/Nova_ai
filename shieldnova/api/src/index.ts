export interface Env {
  DB: D1Database;
  ADMIN_TOKEN: string;
  LICENSE_PEPPER: string;
  SCANNER_URL?: string;
  SCANNER_TOKEN?: string;
}

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET,POST,OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type,Authorization,X-Scan-Consent",
  "Content-Type": "application/json; charset=utf-8",
};

function response(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), { status, headers: corsHeaders });
}
function jsonError(message: string, status = 400) {
  return response({ ok: false, error: message }, status);
}
function isPlan(value: unknown): value is 30 | 90 | 180 | 365 {
  return value === 30 || value === 90 || value === 180 || value === 365;
}
function id() { return crypto.randomUUID(); }
function randomCode() {
  const bytes = crypto.getRandomValues(new Uint8Array(18));
  return "SN-" + Array.from(bytes, b => b.toString(16).padStart(2, "0").toUpperCase()).join("").match(/.{1,6}/g)!.join("-");
}
async function digest(value: string) {
  const bytes = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return Array.from(new Uint8Array(bytes), b => b.toString(16).padStart(2, "0")).join("");
}
async function readBody(request: Request) {
  try { return await request.json() as Record<string, unknown>; }
  catch { return null; }
}
function authorized(request: Request, env: Env) {
  return !!env.ADMIN_TOKEN && request.headers.get("Authorization") === `Bearer ${env.ADMIN_TOKEN}`;
}
async function admin(request: Request, env: Env) {
  return authorized(request, env) ? null : jsonError("دسترسی مدیر مجاز نیست", 401);
}


const MAX_APK_BYTES = 30 * 1024 * 1024;
async function allowApkScan(request: Request, env: Env): Promise<boolean> {
  const ip = request.headers.get("CF-Connecting-IP") || "unknown";
  const ipHash = await digest(ip + (env.SCANNER_TOKEN || ""));
  const now = Math.floor(Date.now() / 1000);
  const windowStart = Math.floor(now / 60) * 60;
  await env.DB.prepare(
    `INSERT INTO scan_rate_limits (ip_hash, window_start, requests) VALUES (?, ?, 1)
     ON CONFLICT(ip_hash) DO UPDATE SET
       requests = CASE WHEN scan_rate_limits.window_start < excluded.window_start THEN 1 ELSE scan_rate_limits.requests + 1 END,
       window_start = CASE WHEN scan_rate_limits.window_start < excluded.window_start THEN excluded.window_start ELSE scan_rate_limits.window_start END`
  ).bind(ipHash, windowStart).run();
  const row = await env.DB.prepare(
    "SELECT requests FROM scan_rate_limits WHERE ip_hash = ?"
  ).bind(ipHash).first<{ requests: number }>();
  await env.DB.prepare("DELETE FROM scan_rate_limits WHERE window_start < ?").bind(windowStart - 86400).run();
  return !!row && row.requests <= 5;
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    if (request.method === "OPTIONS") return new Response(null, { headers: corsHeaders });
    const url = new URL(request.url);
    const path = url.pathname.replace(/\/$/, "") || "/";


    if (request.method === "POST" && path === "/scan/apk") {
      if (request.headers.get("X-Scan-Consent") !== "true") {
        return jsonError("ارسال فایل بدون رضایت صریح مجاز نیست", 400);
      }
      if (!env.SCANNER_URL || !env.SCANNER_TOKEN) {
        return jsonError("موتور اسکن ابری هنوز پیکربندی نشده است", 503);
      }
      const contentLengthHeader = request.headers.get("Content-Length");
      const contentLength = Number(contentLengthHeader || "0");
      if (!contentLengthHeader || !Number.isFinite(contentLength) || contentLength < 1) {
        return jsonError("طول درخواست باید مشخص باشد", 411);
      }
      if (contentLength > MAX_APK_BYTES + 1024 * 1024) {
        return jsonError("حجم درخواست از سقف ۳۰ مگابایت بیشتر است", 413);
      }
      try {
        if (!(await allowApkScan(request, env))) return jsonError("سقف درخواست اسکن موقتاً پر شده است؛ یک دقیقه بعد تلاش کن", 429);
      } catch {
        return jsonError("محدودکننده درخواست اسکن در دسترس نیست", 503);
      }
      let form: FormData;
      try { form = await request.formData(); }
      catch { return jsonError("فرمت ارسال فایل معتبر نیست"); }
      const uploaded = form.get("file");
      if (!(uploaded instanceof File)) return jsonError("فایل APK ارسال نشده است");
      if (!uploaded.name.toLowerCase().endsWith(".apk")) return jsonError("فقط فایل APK پذیرفته می‌شود", 415);
      if (uploaded.size < 1 || uploaded.size > MAX_APK_BYTES) return jsonError("حجم فایل باید بین ۱ بایت تا ۳۰ مگابایت باشد", 413);
      if (uploaded.type && !["application/vnd.android.package-archive", "application/octet-stream"].includes(uploaded.type)) {
        return jsonError("نوع فایل پشتیبانی نمی‌شود", 415);
      }
      try {
        const scannerForm = new FormData();
        scannerForm.set("file", uploaded, "selected.apk");
        const scannerBase = env.SCANNER_URL.endsWith("/") ? env.SCANNER_URL.slice(0, -1) : env.SCANNER_URL;
        const upstream = await fetch(scannerBase + "/scan", {
          method: "POST",
          headers: {
            "Authorization": `Bearer ${env.SCANNER_TOKEN}`,
            "X-Scan-Consent": "true"
          },
          body: scannerForm
        });
        const payload = await upstream.json().catch(() => null);
        if (!payload || typeof payload !== "object") return jsonError("پاسخ موتور اسکن قابل‌خواندن نیست", 502);
        return response(payload, upstream.status);
      } catch {
        return jsonError("ارتباط امن با موتور اسکن برقرار نشد؛ نتیجه‌ای صادر نشده است", 502);
      }
    }

    if (request.method === "GET" && path === "/health") {
      return response({ ok: true, service: "ShieldNova API", version: 1 });
    }

    if (request.method === "POST" && path === "/orders") {
      const body = await readBody(request);
      if (!body) return jsonError("بدنه درخواست نامعتبر است");
      const name = String(body.customerName ?? "").trim();
      const contact = String(body.contact ?? "").trim();
      const reference = String(body.paymentReference ?? "").trim();
      const plan = body.planDays;
      if (name.length < 2 || name.length > 100 || contact.length < 5 || contact.length > 120 ||
          reference.length < 4 || reference.length > 160 || !isPlan(plan)) {
        return jsonError("اطلاعات سفارش کامل یا معتبر نیست");
      }
      const orderId = id();
      await env.DB.prepare(
        "INSERT INTO orders (id, customer_name, contact, plan_days, payment_reference) VALUES (?, ?, ?, ?, ?)"
      ).bind(orderId, name, contact, plan, reference).run();
      return response({ ok: true, orderId, status: "pending" }, 201);
    }

    if (path.startsWith("/admin/")) {
      const denied = await admin(request, env);
      if (denied) return denied;
    }

    if (request.method === "GET" && path === "/admin/orders") {
      const { results } = await env.DB.prepare(
        "SELECT id, customer_name, contact, plan_days, payment_reference, status, created_at FROM orders ORDER BY created_at DESC LIMIT 200"
      ).all();
      return response({ ok: true, orders: results });
    }

    const approve = path.match(/^\/admin\/orders\/([\w-]+)\/review$/);
    if (request.method === "POST" && approve) {
      const body = await readBody(request);
      const decision = body?.decision;
      if (decision !== "approve" && decision !== "reject") return jsonError("تصمیم نامعتبر است");
      const order = await env.DB.prepare("SELECT * FROM orders WHERE id = ?").bind(approve[1]).first<{
        id: string; plan_days: number; status: string;
      }>();
      if (!order) return jsonError("سفارش پیدا نشد", 404);
      if (order.status !== "pending") return jsonError("این سفارش قبلاً بررسی شده", 409);
      if (decision === "reject") {
        await env.DB.prepare("UPDATE orders SET status='rejected', reviewed_at=datetime('now') WHERE id=?").bind(order.id).run();
        return response({ ok: true, status: "rejected" });
      }
      const code = randomCode();
      const licenseId = id();
      const codeHash = await digest(code + env.LICENSE_PEPPER);
      const expiry = new Date(Date.now() + order.plan_days * 86400000).toISOString();
      await env.DB.batch([
        env.DB.prepare("UPDATE orders SET status='approved', reviewed_at=datetime('now') WHERE id=? AND status='pending'").bind(order.id),
        env.DB.prepare("INSERT INTO licenses (id, order_id, code_hash, plan_days, expires_at) VALUES (?, ?, ?, ?, ?)")
          .bind(licenseId, order.id, codeHash, order.plan_days, expiry),
        env.DB.prepare("INSERT INTO license_events (license_id, event, detail) VALUES (?, 'issued', 'Manual payment approved')").bind(licenseId)
      ]);
      return response({ ok: true, status: "approved", licenseCode: code, expiresAt: expiry });
    }

    if (request.method === "POST" && path === "/licenses/activate") {
      const body = await readBody(request);
      const code = String(body?.licenseCode ?? "").trim();
      const device = String(body?.deviceId ?? "").trim();
      if (code.length < 10 || code.length > 100 || device.length < 8 || device.length > 200) return jsonError("کد یا شناسه دستگاه معتبر نیست");
      const codeHash = await digest(code + env.LICENSE_PEPPER);
      const license = await env.DB.prepare("SELECT * FROM licenses WHERE code_hash=?").bind(codeHash).first<{
        id: string; status: string; expires_at: string; device_id: string | null;
      }>();
      if (!license || license.status !== "active") return jsonError("لایسنس معتبر نیست", 404);
      if (Date.parse(license.expires_at) <= Date.now()) return jsonError("اعتبار لایسنس به پایان رسیده است", 403);
      if (license.device_id && license.device_id !== device) return jsonError("این لایسنس به دستگاه دیگری متصل است", 409);
      if (!license.device_id) {
        const result = await env.DB.prepare("UPDATE licenses SET device_id=?, activated_at=datetime('now') WHERE id=? AND device_id IS NULL")
          .bind(device, license.id).run();
        if (!result.success || result.meta.changes !== 1) return jsonError("فعال‌سازی هم‌زمان انجام شد؛ دوباره تلاش کنید", 409);
        await env.DB.prepare("INSERT INTO license_events (license_id, event, device_id) VALUES (?, 'activated', ?)")
          .bind(license.id, device).run();
      }
      return response({ ok: true, active: true, expiresAt: license.expires_at });
    }

    if (request.method === "POST" && path === "/licenses/validate") {
      const body = await readBody(request);
      const code = String(body?.licenseCode ?? "").trim();
      const device = String(body?.deviceId ?? "").trim();
      if (!code || !device) return jsonError("کد و شناسه دستگاه الزامی است");
      const codeHash = await digest(code + env.LICENSE_PEPPER);
      const license = await env.DB.prepare("SELECT status, expires_at, device_id FROM licenses WHERE code_hash=?").bind(codeHash).first<{
        status: string; expires_at: string; device_id: string | null;
      }>();
      const valid = !!license && license.status === "active" && Date.parse(license.expires_at) > Date.now() && license.device_id === device;
      return response({ ok: true, valid, expiresAt: license?.expires_at ?? null });
    }

    const transfer = path.match(/^\/admin\/licenses\/([\w-]+)\/transfer$/);
    if (request.method === "POST" && transfer) {
      const body = await readBody(request);
      const newDevice = String(body?.newDeviceId ?? "").trim();
      if (newDevice.length < 8 || newDevice.length > 200) return jsonError("شناسه دستگاه جدید معتبر نیست");
      const license = await env.DB.prepare("SELECT id FROM licenses WHERE id=? AND status='active'").bind(transfer[1]).first<{id:string}>();
      if (!license) return jsonError("لایسنس فعال پیدا نشد", 404);
      await env.DB.batch([
        env.DB.prepare("UPDATE licenses SET device_id=?, activated_at=datetime('now') WHERE id=?").bind(newDevice, license.id),
        env.DB.prepare("INSERT INTO license_events (license_id, event, device_id, detail) VALUES (?, 'device_transferred', ?, 'Admin-approved transfer')").bind(license.id, newDevice)
      ]);
      return response({ ok: true, deviceId: newDevice });
    }

    const revoke = path.match(/^\/admin\/licenses\/([\w-]+)\/revoke$/);
    if (request.method === "POST" && revoke) {
      const result = await env.DB.prepare("UPDATE licenses SET status='revoked' WHERE id=? AND status='active'").bind(revoke[1]).run();
      if (result.meta.changes !== 1) return jsonError("لایسنس فعال پیدا نشد", 404);
      await env.DB.prepare("INSERT INTO license_events (license_id, event, detail) VALUES (?, 'revoked', 'Admin action')").bind(revoke[1]).run();
      return response({ ok: true, status: "revoked" });
    }

    return jsonError("مسیر پیدا نشد", 404);
  }
};
