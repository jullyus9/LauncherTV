import express from "express";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import bcrypt from "bcryptjs";
import jwt from "jsonwebtoken";
import pg from "pg";
import crypto from "node:crypto";
import path from "node:path";
import { fileURLToPath } from "node:url";

const { Pool } = pg;
const required = ["DATABASE_URL", "JWT_SECRET", "ADMIN_EMAIL", "ADMIN_PASSWORD", "CORS_ORIGIN"];
for (const key of required) if (!process.env[key]) throw new Error(`Variável obrigatória ausente: ${key}`);
if (process.env.JWT_SECRET.length < 32) throw new Error("JWT_SECRET precisa ter pelo menos 32 caracteres.");

const pool = new Pool({ connectionString: process.env.DATABASE_URL, ssl: process.env.NODE_ENV === "production" ? { rejectUnauthorized: true } : false });
const app = express();
const here = path.dirname(fileURLToPath(import.meta.url));
app.disable("x-powered-by");
app.use(helmet({ contentSecurityPolicy: { directives: { defaultSrc: ["'self'"], scriptSrc: ["'self'"], styleSrc: ["'self'", "'unsafe-inline'"], imgSrc: ["'self'", "data:", "https:"] } } }));
app.use(express.json({ limit: "64kb" }));
app.use((req, res, next) => {
  const origin = req.get("origin");
  if (origin && origin !== process.env.CORS_ORIGIN) return res.status(403).json({ error: "Origem não autorizada." });
  if (origin) res.setHeader("Access-Control-Allow-Origin", origin);
  res.setHeader("Vary", "Origin");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
  res.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
  if (req.method === "OPTIONS") return res.sendStatus(204);
  next();
});
const loginLimit = rateLimit({ windowMs: 15 * 60 * 1000, limit: 8, standardHeaders: true, legacyHeaders: false });
const sign = (claims) => jwt.sign(claims, process.env.JWT_SECRET, { expiresIn: claims.role === "admin" ? "8h" : "30d", issuer: "launchertv-api", audience: "launchertv" });
const auth = (role) => (req, res, next) => {
  try {
    const token = (req.get("authorization") || "").replace(/^Bearer /i, "");
    const claims = jwt.verify(token, process.env.JWT_SECRET, { issuer: "launchertv-api", audience: "launchertv" });
    if (role && claims.role !== role) return res.status(403).json({ error: "Permissão insuficiente." });
    req.claims = claims; next();
  } catch { return res.status(401).json({ error: "Autenticação inválida ou expirada." }); }
};
const audit = async (adminId, action, entityType, entityId = null, details = {}) => {
  await pool.query("INSERT INTO audit_logs(admin_id,action,entity_type,entity_id,details) VALUES($1,$2,$3,$4,$5)", [adminId, action, entityType, entityId, details]);
};
const asyncRoute = (fn) => (req, res, next) => Promise.resolve(fn(req, res, next)).catch(next);

await pool.query(`CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE TABLE IF NOT EXISTS admins (id BIGSERIAL PRIMARY KEY,email TEXT UNIQUE NOT NULL,password_hash TEXT NOT NULL,active BOOLEAN NOT NULL DEFAULT TRUE,created_at TIMESTAMPTZ NOT NULL DEFAULT NOW());`);
const hash = await bcrypt.hash(process.env.ADMIN_PASSWORD, 12);
await pool.query("INSERT INTO admins(email,password_hash) VALUES($1,$2) ON CONFLICT(email) DO NOTHING", [process.env.ADMIN_EMAIL.toLowerCase(), hash]);

app.get("/health", asyncRoute(async (_req, res) => {
  await pool.query("SELECT 1"); res.json({ status: "ok", service: "LauncherTV API" });
}));
app.post("/api/admin/login", loginLimit, asyncRoute(async (req, res) => {
  const email = String(req.body?.email || "").toLowerCase().trim();
  const password = String(req.body?.password || "");
  const result = await pool.query("SELECT id,email,password_hash,active FROM admins WHERE email=$1", [email]);
  const admin = result.rows[0];
  if (!admin || !admin.active || !(await bcrypt.compare(password, admin.password_hash))) return res.status(401).json({ error: "E-mail ou senha inválidos." });
  res.json({ token: sign({ sub: String(admin.id), role: "admin", email: admin.email }), expiresIn: 28800 });
}));
app.get("/api/admin/summary", auth("admin"), asyncRoute(async (_req, res) => {
  const [clients, devices, apps, credits, licenses] = await Promise.all([
    pool.query("SELECT COUNT(*)::int AS total FROM clients WHERE active"),
    pool.query("SELECT COUNT(*)::int AS total FROM devices WHERE active"),
    pool.query("SELECT COUNT(*)::int AS total FROM apps WHERE visible"),
    pool.query("SELECT COALESCE(SUM(balance),0)::int AS total FROM credit_wallets"),
    pool.query("SELECT COUNT(*)::int AS total FROM licenses WHERE status='active' AND expires_at>NOW()")
  ]);
  res.json({ clients: clients.rows[0].total, devices: devices.rows[0].total, apps: apps.rows[0].total, credits: credits.rows[0].total, activeLicenses: licenses.rows[0].total });
}));
app.get("/api/admin/apps", auth("admin"), asyncRoute(async (_req, res) => {
  const r = await pool.query("SELECT id,name,package_name,icon_url,category,visible,sort_order FROM apps ORDER BY sort_order,name");
  res.json(r.rows);
}));
app.post("/api/admin/apps", auth("admin"), asyncRoute(async (req, res) => {
  const { name, packageName, iconUrl = null, category = "Geral", visible = true, sortOrder = 0 } = req.body || {};
  if (!name?.trim() || !/^[A-Za-z0-9_]+(\.[A-Za-z0-9_]+)+$/.test(packageName || "")) return res.status(400).json({ error: "Informe nome e identificador de pacote Android válido." });
  if (iconUrl && !/^https:\/\//i.test(iconUrl)) return res.status(400).json({ error: "O ícone deve usar HTTPS." });
  const r = await pool.query("INSERT INTO apps(name,package_name,icon_url,category,visible,sort_order) VALUES($1,$2,$3,$4,$5,$6) RETURNING *", [name.trim(), packageName, iconUrl, category, !!visible, Number(sortOrder) || 0]);
  await audit(req.claims.sub, "app.created", "app", r.rows[0].id, { name: r.rows[0].name });
  res.status(201).json(r.rows[0]);
}));
app.put("/api/admin/apps/:id", auth("admin"), asyncRoute(async (req, res) => {
  const { name, packageName, iconUrl = null, category = "Geral", visible = true, sortOrder = 0 } = req.body || {};
  if (!name?.trim() || !/^[A-Za-z0-9_]+(\.[A-Za-z0-9_]+)+$/.test(packageName || "")) return res.status(400).json({ error: "Dados do aplicativo inválidos." });
  const r = await pool.query("UPDATE apps SET name=$1,package_name=$2,icon_url=$3,category=$4,visible=$5,sort_order=$6,updated_at=NOW() WHERE id=$7 RETURNING *", [name.trim(), packageName, iconUrl, category, !!visible, Number(sortOrder) || 0, req.params.id]);
  if (!r.rowCount) return res.sendStatus(404);
  await audit(req.claims.sub, "app.updated", "app", req.params.id);
  res.json(r.rows[0]);
}));
app.delete("/api/admin/apps/:id", auth("admin"), asyncRoute(async (req, res) => {
  const r = await pool.query("DELETE FROM apps WHERE id=$1 RETURNING id", [req.params.id]);
  if (!r.rowCount) return res.sendStatus(404);
  await audit(req.claims.sub, "app.deleted", "app", req.params.id);
  res.sendStatus(204);
}));
app.get("/api/admin/clients", auth("admin"), asyncRoute(async (_req, res) => {
  const r = await pool.query("SELECT c.id,c.name,c.contact,c.active,COALESCE(w.balance,0)::int AS credits,COUNT(DISTINCT d.id)::int AS devices FROM clients c LEFT JOIN credit_wallets w ON w.client_id=c.id LEFT JOIN devices d ON d.client_id=c.id GROUP BY c.id,w.balance ORDER BY c.name");
  res.json(r.rows);
}));
app.post("/api/admin/clients", auth("admin"), asyncRoute(async (req, res) => {
  const { name, contact = null, notes = null } = req.body || {};
  if (!name?.trim()) return res.status(400).json({ error: "Nome do cliente obrigatório." });
  const c = await pool.connect();
  try {
    await c.query("BEGIN");
    const r = await c.query("INSERT INTO clients(name,contact,notes) VALUES($1,$2,$3) RETURNING *", [name.trim(), contact, notes]);
    await c.query("INSERT INTO credit_wallets(client_id,balance) VALUES($1,0)", [r.rows[0].id]);
    await c.query("COMMIT"); await audit(req.claims.sub, "client.created", "client", r.rows[0].id);
    res.status(201).json(r.rows[0]);
  } catch (e) { await c.query("ROLLBACK"); throw e; } finally { c.release(); }
}));
app.post("/api/admin/clients/:id/credits", auth("admin"), asyncRoute(async (req, res) => {
  const amount = Number(req.body?.amount);
  const reason = String(req.body?.reason || "").trim();
  if (!Number.isSafeInteger(amount) || amount <= 0 || amount > 10000 || !reason) return res.status(400).json({ error: "Quantidade positiva e justificativa obrigatórias." });
  const c = await pool.connect();
  try {
    await c.query("BEGIN");
    const w = await c.query("INSERT INTO credit_wallets(client_id,balance) VALUES($1,$2) ON CONFLICT(client_id) DO UPDATE SET balance=credit_wallets.balance+EXCLUDED.balance RETURNING balance", [req.params.id, amount]);
    await c.query("INSERT INTO credit_ledger(client_id,delta,reason,admin_id) VALUES($1,$2,$3,$4)", [req.params.id, amount, reason, req.claims.sub]);
    await c.query("COMMIT"); await audit(req.claims.sub, "credits.added", "client", req.params.id, { amount, reason });
    res.json({ balance: w.rows[0].balance });
  } catch (e) { await c.query("ROLLBACK"); throw e; } finally { c.release(); }
}));
app.post("/api/admin/devices/:id/grant-30-days", auth("admin"), asyncRoute(async (req, res) => {
  const c = await pool.connect();
  try {
    await c.query("BEGIN");
    const d = await c.query("SELECT id,client_id FROM devices WHERE id=$1 AND active FOR UPDATE", [req.params.id]);
    if (!d.rowCount || !d.rows[0].client_id) { await c.query("ROLLBACK"); return res.status(404).json({ error: "Dispositivo ou cliente não encontrado." }); }
    const clientId = d.rows[0].client_id;
    const w = await c.query("SELECT balance FROM credit_wallets WHERE client_id=$1 FOR UPDATE", [clientId]);
    if (!w.rowCount || w.rows[0].balance < 1) { await c.query("ROLLBACK"); return res.status(409).json({ error: "Cliente sem créditos disponíveis." }); }
    const start = await c.query("SELECT GREATEST(NOW(),COALESCE(MAX(expires_at),NOW())) AS starts_at FROM licenses WHERE device_id=$1 AND status='active'", [req.params.id]);
    const lic = await c.query("INSERT INTO licenses(client_id,device_id,starts_at,expires_at,admin_id) VALUES($1,$2,$3,$3 + INTERVAL '30 days',$4) RETURNING id,starts_at,expires_at", [clientId, req.params.id, start.rows[0].starts_at, req.claims.sub]);
    await c.query("UPDATE credit_wallets SET balance=balance-1 WHERE client_id=$1", [clientId]);
    await c.query("INSERT INTO credit_ledger(client_id,delta,reason,admin_id) VALUES($1,-1,$2,$3)", [clientId, "Licença de 30 dias para dispositivo " + req.params.id, req.claims.sub]);
    await c.query("COMMIT"); await audit(req.claims.sub, "license.granted", "device", req.params.id, { licenseId: lic.rows[0].id });
    res.status(201).json(lic.rows[0]);
  } catch (e) { await c.query("ROLLBACK"); throw e; } finally { c.release(); }
}));
app.get("/api/admin/audit", auth("admin"), asyncRoute(async (req, res) => {
  const r = await pool.query("SELECT id,admin_id,device_id,action,entity_type,entity_id,details,created_at FROM audit_logs ORDER BY created_at DESC LIMIT 200");
  res.json(r.rows);
}));

app.get("/api/admin/devices", auth("admin"), asyncRoute(async (_req, res) => {
  const r = await pool.query("SELECT d.id,d.name,d.active,d.last_seen_at,c.name AS client_name,g.name AS group_name FROM devices d LEFT JOIN clients c ON c.id=d.client_id LEFT JOIN device_groups g ON g.id=d.group_id ORDER BY d.created_at DESC");
  res.json(r.rows);
}));
app.post("/api/admin/devices", auth("admin"), asyncRoute(async (req, res) => {
  const { name, clientId = null, groupId = null } = req.body || {};
  if (!name?.trim()) return res.status(400).json({ error: "Nome do dispositivo obrigatório." });
  const pairingCode = crypto.randomInt(10000000, 99999999).toString();
  const pairingHash = await bcrypt.hash(pairingCode, 10);
  const r = await pool.query("INSERT INTO devices(name,client_id,group_id,pairing_code_hash,pairing_expires_at) VALUES($1,$2,$3,$4,NOW()+INTERVAL '15 minutes') RETURNING id,name,pairing_expires_at", [name.trim(), clientId, groupId, pairingHash]);
  await audit(req.claims.sub, "device.created", "device", r.rows[0].id);
  res.status(201).json({ ...r.rows[0], pairingCode });
}));
app.post("/api/device/pair", loginLimit, asyncRoute(async (req, res) => {
  const deviceId = String(req.body?.deviceId || "");
  const code = String(req.body?.pairingCode || "");
  const r = await pool.query("SELECT id,pairing_code_hash,pairing_expires_at,active FROM devices WHERE id=$1", [deviceId]);
  const d = r.rows[0];
  if (!d || !d.active || !d.pairing_code_hash || new Date(d.pairing_expires_at) < new Date() || !(await bcrypt.compare(code, d.pairing_code_hash))) return res.status(401).json({ error: "Código de pareamento inválido ou expirado." });
  await pool.query("UPDATE devices SET pairing_code_hash=NULL,pairing_expires_at=NULL,last_seen_at=NOW() WHERE id=$1", [deviceId]);
  res.json({ deviceToken: sign({ sub: deviceId, role: "device" }), expiresIn: 2592000 });
}));
app.get("/api/admin/groups", auth("admin"), asyncRoute(async (_req, res) => {
  const r = await pool.query("SELECT g.id,g.name,COUNT(d.id)::int AS devices FROM device_groups g LEFT JOIN devices d ON d.group_id=g.id GROUP BY g.id ORDER BY g.name");
  res.json(r.rows);
}));
app.post("/api/admin/groups", auth("admin"), asyncRoute(async (req, res) => {
  const name = String(req.body?.name || "").trim();
  if (!name) return res.status(400).json({ error: "Nome do grupo obrigatório." });
  const r = await pool.query("INSERT INTO device_groups(name) VALUES($1) RETURNING *", [name]);
  await audit(req.claims.sub, "group.created", "group", r.rows[0].id);
  res.status(201).json(r.rows[0]);
}));
app.put("/api/admin/devices/:id/group", auth("admin"), asyncRoute(async (req, res) => {
  const groupId = req.body?.groupId || null;
  const r = await pool.query("UPDATE devices SET group_id=$1 WHERE id=$2 RETURNING id,group_id", [groupId, req.params.id]);
  if (!r.rowCount) return res.sendStatus(404);
  await audit(req.claims.sub, "device.group_changed", "device", req.params.id, { groupId });
  res.json(r.rows[0]);
}));
app.post("/api/admin/apps/:id/targets", auth("admin"), asyncRoute(async (req, res) => {
  const { deviceIds = [], groupIds = [] } = req.body || {};
  if (!Array.isArray(deviceIds) || !Array.isArray(groupIds) || deviceIds.length + groupIds.length > 500) return res.status(400).json({ error: "Destinos inválidos." });
  const c = await pool.connect();
  try {
    await c.query("BEGIN");
    await c.query("DELETE FROM app_targets WHERE app_id=$1", [req.params.id]);
    for (const id of deviceIds) await c.query("INSERT INTO app_targets(app_id,device_id) VALUES($1,$2)", [req.params.id, id]);
    for (const id of groupIds) await c.query("INSERT INTO app_targets(app_id,group_id) VALUES($1,$2)", [req.params.id, id]);
    await c.query("COMMIT");
    await audit(req.claims.sub, "app.targets_changed", "app", req.params.id, { deviceIds, groupIds });
    res.json({ assignedDevices: deviceIds.length, assignedGroups: groupIds.length });
  } catch (e) { await c.query("ROLLBACK"); throw e; } finally { c.release(); }
}));
app.post("/api/admin/config/publish", auth("admin"), asyncRoute(async (req, res) => {
  const r = await pool.query(`SELECT a.id,a.name,a.package_name AS "packageName",a.icon_url AS "iconUrl",a.category,a.sort_order AS "sortOrder"
    FROM apps a WHERE a.visible AND EXISTS (
      SELECT 1 FROM app_targets t LEFT JOIN devices td ON td.id=t.device_id
      LEFT JOIN devices gd ON gd.group_id=t.group_id
      WHERE t.app_id=a.id AND (td.id IS NOT NULL OR gd.id IS NOT NULL)
    ) ORDER BY a.sort_order,a.name`);
  const revision = await pool.query("SELECT COALESCE(MAX(revision),0)+1 AS revision FROM config_versions");
  const payload = { apps: r.rows, publishedAt: new Date().toISOString() };
  await pool.query("INSERT INTO config_versions(revision,payload,published_by) VALUES($1,$2,$3)", [revision.rows[0].revision, payload, req.claims.sub]);
  await audit(req.claims.sub, "config.published", "config", String(revision.rows[0].revision), { appCount: r.rowCount });
  res.json({ revision: revision.rows[0].revision, appCount: r.rowCount });
}));

app.get("/api/device/config", auth("device"), asyncRoute(async (req, res) => {
  const d = await pool.query("SELECT id,client_id,active FROM devices WHERE id=$1", [req.claims.sub]);
  if (!d.rowCount || !d.rows[0].active) return res.status(403).json({ error: "Dispositivo desativado." });
  const lic = await pool.query("SELECT expires_at FROM licenses WHERE device_id=$1 AND status='active' AND expires_at>NOW() ORDER BY expires_at DESC LIMIT 1", [req.claims.sub]);
  if (!lic.rowCount) return res.status(403).json({ error: "Licença expirada ou inexistente." });
  const cfg = await pool.query("SELECT revision,payload FROM config_versions ORDER BY revision DESC LIMIT 1");
  const device = await pool.query("SELECT group_id FROM devices WHERE id=$1", [req.claims.sub]);
  const apps = await pool.query(`SELECT DISTINCT a.id,a.name,a.package_name AS "packageName",a.icon_url AS "iconUrl",a.category,a.sort_order AS "sortOrder"
    FROM apps a JOIN app_targets t ON t.app_id=a.id
    WHERE a.visible AND (t.device_id=$1 OR (t.group_id IS NOT NULL AND t.group_id=$2))
    ORDER BY a.sort_order,a.name`, [req.claims.sub, device.rows[0].group_id]);
  await pool.query("UPDATE devices SET last_seen_at=NOW() WHERE id=$1", [req.claims.sub]);
  res.json({ licenseExpiresAt: lic.rows[0].expires_at, revision: cfg.rows[0]?.revision || 0, config: { apps: apps.rows } });
}));
app.use("/admin", express.static(path.join(here, "../public")));
app.use((err, _req, res, _next) => {
  console.error(err);
  res.status(500).json({ error: "Erro interno. Consulte os logs do servidor." });
});
const port = Number(process.env.PORT || 8080);
app.listen(port, "0.0.0.0", () => console.log(`LauncherTV API ouvindo na porta ${port}`));
