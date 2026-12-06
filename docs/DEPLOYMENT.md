# تشغيل MANW بدون بطاقة بنكية

الخطة الجديدة تشغّل الوسيط وبوت Telegram على هاتف Android الأساسي باستخدام Termux. قاعدة البيانات SQLite محلية، ولا تحتاج Neon أو Render أو بطاقة دفع.

## المتطلبات
- Termux من مصدره الرسمي (يفضّل F-Droid أو GitHub الرسمي).
- Node.js 22.5 أو أحدث.
- اتصال إنترنت على الهاتف الأساسي.
- تثبيت cloudflared من مستودعات Termux لتوفير رابط HTTPS مؤقت لباقي الهواتف.

## 1) تجهيز Termux على الهاتف الأساسي

افتح Termux ونفّذ:

```sh
pkg update -y && pkg upgrade -y
pkg install -y git nodejs-lts cloudflared openssl-tool
node -v
cloudflared --version
```

يجب أن يكون Node.js 22.5 أو أحدث لدعم وحدة SQLite المدمجة.

## 2) تنزيل المشروع وتجهيز API

```sh
git clone https://github.com/tmmeee1231-droid/-MANW1.git
cd -- "$HOME/-MANW1/server"
npm install
mkdir -p data
export ADMIN_API_KEY="$(openssl rand -hex 32)"
printf '%s' "$ADMIN_API_KEY" > "$HOME/.manw_admin_key"
chmod 600 "$HOME/.manw_admin_key"
export PORT=3000
export DB_PATH="$PWD/data/manw.sqlite"
npm start
```

اترك هذه الجلسة مفتوحة. افتح جلسة Termux ثانية لاختبار الخادم:

```sh
curl http://127.0.0.1:3000/health
```

يجب أن ترى JSON فيه `"ok":true`.

## 3) إنشاء رابط HTTPS مجاني مؤقت

في جلسة Termux ثانية:

```sh
pkg install -y cloudflared
cloudflared tunnel --url http://127.0.0.1:3000
```

سيظهر رابط مثل `https://random-words.trycloudflare.com`. هذا مثال فقط؛ استخدم الرابط الحقيقي الذي يظهر عندك. لا تحتاج حساب Cloudflare أو دومين أو بطاقة دفع لإنشاء Quick Tunnel.

**مهم:** الرابط مؤقت ويتغير عند إعادة تشغيل النفق، ويتوقف عند إغلاق Termux أو انقطاع العملية. أي شخص يحصل على الرابط يستطيع الوصول إلى نقاط API العامة؛ لذلك لا تنشره علنًا. أوامر الإدارة محمية بمفتاح سري، ورموز ربط الأجهزة عشوائية. لا ترسل المفتاح السري في المحادثة.

## 4) تشغيل بوت Telegram

في جلسة Termux ثالثة:

```sh
cd -- "$HOME/-MANW1/bot"
npm install
cp .env.example .env
nano .env
```

عدّل القيم داخل الملف:
- `TELEGRAM_BOT_TOKEN`: توكن BotFather.
- `TELEGRAM_ALLOWED_USER_IDS`: رقم Telegram user ID الخاص بك فقط.
- `MANW_API_URL`: رابط Quick Tunnel الحقيقي.
- `ADMIN_API_KEY`: نفس المفتاح الذي أنشأته في جلسة API.

ثم شغّل:

```sh
export ADMIN_API_KEY="$(cat "$HOME/.manw_admin_key")"
set -a
. ./.env
set +a
export ADMIN_API_KEY="$(cat "$HOME/.manw_admin_key")"
npm start
```

اترك الجلسات الثلاث تعمل. لا تضع ملف `.env` أو قاعدة البيانات أو أي توكن في GitHub.

## 5) ربط الهواتف

1. افتح البوت وأرسل `/pair`.
2. خذ رمز الربط المؤقت.
3. افتح التطبيق على الهاتف الشخصي الآخر.
4. ضع رابط Quick Tunnel في خانة رابط الخادم، ثم اسم الهاتف ورمز الربط.
5. اضغط «ربط هذا الهاتف»، ثم «اختبار الاتصال بالخادم».
6. في البوت أرسل `/devices` لمراجعة الأجهزة.

## تشغيل Termux في الخلفية
- عطّل تحسين البطارية لتطبيق Termux من إعدادات Android إن رغبت في إبقائه يعمل.
- استخدم `termux-wake-lock` بعد تثبيت إضافة Termux:API عند الحاجة.
- نظام Android قد يوقف العمليات بالخلفية؛ لا يوجد ضمان تشغيل دائم.
- لا تغلق جلسة API أو جلسة cloudflared أو جلسة البوت.

## الحدود الحالية
- هذه نسخة اختبار مجانية وليست استضافة دائمة؛ رابط النفق مؤقت.
- إذا أُعيد تشغيل النفق، حدّث `MANW_API_URL` في ملف البوت ورابط الخادم داخل كل تطبيق.
- النطاق الحالي: الاقتران، heartbeat، عرض الأجهزة، وإلغاء الربط فقط.
- لا يوجد تنفيذ أوامر تحكم عن بعد أو وصول خفي للكاميرا/الميكروفون. أي صلاحية Android تبقى تحت تحكم صاحب الهاتف.
