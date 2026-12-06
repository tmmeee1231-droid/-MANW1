const TOKEN = process.env.TELEGRAM_BOT_TOKEN;
const API_URL = (process.env.MANW_API_URL || "").replace(/\/$/, "");
const ADMIN_API_KEY = process.env.ADMIN_API_KEY;
const ALLOWED_IDS = new Set(
  (process.env.TELEGRAM_ALLOWED_USER_IDS || "")
    .split(",").map(x => x.trim()).filter(Boolean)
);

if (!TOKEN || !API_URL || !ADMIN_API_KEY || ALLOWED_IDS.size === 0) {
  console.error("Set TELEGRAM_BOT_TOKEN, MANW_API_URL, ADMIN_API_KEY and TELEGRAM_ALLOWED_USER_IDS");
  process.exit(1);
}

const telegram = async (method, body = {}) => {
  const response = await fetch(`https://api.telegram.org/bot${TOKEN}/${method}`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify(body)
  });
  const data = await response.json();
  if (!response.ok || !data.ok) throw new Error(data.description || "Telegram API error");
  return data.result;
};

const api = async (path, method = "GET") => {
  const response = await fetch(`${API_URL}${path}`, {
    method,
    headers: { authorization: `Bearer ${ADMIN_API_KEY}`, "content-type": "application/json" }
  });
  const data = await response.json();
  if (!response.ok) throw new Error(data.error || "MANW API error");
  return data;
};

const send = (chatId, text) => telegram("sendMessage", { chat_id: chatId, text });

async function handle(update) {
  const message = update.message;
  if (!message?.text) return;
  const chatId = message.chat.id;
  const senderId = String(message.from?.id || "");
  if (!ALLOWED_IDS.has(senderId)) {
    await send(chatId, "غير مصرح لك باستخدام بوت MANW.");
    return;
  }

  const command = message.text.trim().split(/\s+/)[0].split("@")[0].toLowerCase();
  if (command === "/start" || command === "/help") {
    await send(chatId, "🦅 MANW SHADOW CONTROL\n/devices — عرض الأجهزة المرتبطة\n/pair — إنشاء رمز ربط صالح 5 دقائق");
  } else if (command === "/devices") {
    const { devices } = await api("/v1/devices");
    if (!devices.length) return send(chatId, "لا توجد أجهزة مرتبطة حتى الآن.");
    const lines = devices.map(d => {
      const state = d.revoked_at ? "مفصول" : "مرتبط";
      const seen = d.last_seen_at ? new Date(d.last_seen_at).toLocaleString("en-GB", { timeZone: "UTC" }) + " UTC" : "لم يتصل بعد";
      return `• ${d.name} — ${state}\n  ID: ${d.id}\n  آخر اتصال: ${seen}`;
    });
    await send(chatId, lines.join("\n\n"));
  } else if (command === "/pair") {
    const { code, expiresInSeconds } = await api("/v1/pairing-codes", "POST");
    await send(chatId, `رمز ربط جديد: ${code}\nصالح لمدة ${Math.floor(expiresInSeconds / 60)} دقائق. أدخله داخل تطبيقك على الجهاز الذي تملكه.`);
  } else {
    await send(chatId, "أمر غير معروف. استخدم /help");
  }
}

let offset = 0;
console.log("MANW Telegram bot polling started");
while (true) {
  try {
    const updates = await telegram("getUpdates", { offset, timeout: 50, allowed_updates: ["message"] });
    for (const update of updates) {
      offset = update.update_id + 1;
      try { await handle(update); }
      catch (error) {
        console.error("update handling failed", error);
        if (update.message?.chat?.id) {
          await send(update.message.chat.id, "حصل خطأ في تنفيذ الطلب. راجع حالة الخادم.");
        }
      }
    }
  } catch (error) {
    console.error("polling error", error);
    await new Promise(resolve => setTimeout(resolve, 3000));
  }
}
