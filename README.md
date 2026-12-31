<div align="center">

# SMS Bridge

**Connect Android SIM SMS to Webhooks and Automations reliably, privately, and in order.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-6D28D9?style=flat-square&logo=jetpackcompose&logoColor=white)
![Min SDK](https://img.shields.io/badge/Min_SDK-26_(Android_8.0)-0D9488?style=flat-square)
![Target SDK](https://img.shields.io/badge/Target_SDK-37-0D9488?style=flat-square)
![n8n Ready](https://img.shields.io/badge/n8n-Webhook_Ready-EA4B71?style=flat-square&logo=n8n&logoColor=white)
![Architecture](https://img.shields.io/badge/Architecture-MVVM_%2B_Hilt_%2B_Room-475569?style=flat-square)

*Developed by **Mohatamim*** | Built with [Google AI Studio](https://aistudio.google.com/) | `© 2026 Mohatamim. All rights reserved.`

[Features](#complete-feature-list) | [How It Works](#how-it-works) | [App Setup](#how-to-setup-the-app) | [Webhook Spec](#webhook-specification) | [Language Guides](#receiver-setup-by-language) | [n8n Setup](#n8n-setup-guide) | [GitHub Setup](#github-setup)

</div>

---

## Overview

**SMS Bridge** is a native Android app built with Kotlin, Jetpack Compose, and Material Design 3 that forwards authorized incoming SIM SMS messages to any HTTP `POST` webhook, including custom backends, serverless APIs, and **n8n** workflows.

It uses a local Room FIFO queue, automatic retry backoff, priority-ordered filter rules, QR code setup, custom API key authentication, sender-grouped history browsing with multi-select queueing, and delivery logs in a clean **Violet and Teal glassmorphism** UI.

---

## Complete Feature List

### 1. Incoming SMS Forwarding
- Real-time incoming SIM SMS detection via `SmsReceiver` (protected by `BROADCAST_SMS`).
- Automatic multipart PDU merging so long messages arrive intact as a single event.
- Captures sender, message body, UTC timestamp, and SIM slot (on supported dual-SIM devices).
- SHA-256 deduplication to ignore duplicate system broadcasts.
- Explicit user consent check plus runtime `RECEIVE_SMS` permission before forwarding starts.

### 2. Previous SMS Inbox (Opt-In)
- Browse existing device SMS grouped by sender, with avatar initial, latest message preview, timestamp, and message count.
- Tap any sender card to view the full conversation thread from that sender.
- Search across senders or message text in both the grouped list and thread views.
- Single message actions: tap any message to Queue it or Send Now directly.
- Multi-select batch sending:
  - Long-press any message or sender group, or tap the checklist icon, to enter selection mode.
  - Selections stay active as you switch between senders so you can pick messages from multiple threads.
  - All / None toggle for visible or filtered messages.
  - Tapping a sender group in selection mode selects or deselects that entire conversation.
  - Tapping **Send** queues all selected messages oldest first (skipping duplicates) and sends them one by one in order.
- On-demand permission: `READ_SMS` is never requested at startup or onboarding. It is only requested when you open **Previous SMS** and tap **Allow Access**.

### 3. Webhook Configuration and Security
- Manual `POST` URL entry, clipboard **Paste**, and custom request headers (up to 20 headers).
- Configurable request timeout (`5s` to `60s`, default `15s`).
- **QR Code Scanner** powered by **CameraX and ML Kit**:
  - Accepts plain HTTPS URLs or strict v1 JSON configs (`version`, `url`, `method`).
  - Rejects malformed payloads, unknown fields, non-POST methods, and embedded credentials.
  - Asks for user confirmation before applying any scanned URL.
- **Custom Key Authentication** (optional):
  - Presets for **`X-API-Key`**, **`Authorization: Bearer`**, and **Custom** header names.
  - One-tap **Generate** button creates a 256-bit `SecureRandom` Base64 URL-safe secret key.
  - Show/Hide toggle and one-tap **Copy Key** button.
  - Secret auth header values are excluded from all logs.
- **SSRF and Transport Protection**:
  - HTTPS enforced by default; HTTP redirects (`3xx`) are blocked.
  - Private IP ranges, link-local addresses, and `localhost` are blocked by default (checked on both the URL and resolved DNS addresses).
  - Opt-in **Allow LAN URLs** toggle for local testing.

### 4. Test Webhook and Built-In Setup Guide
- **Test Webhook Dialog** (available on both **Home** and **Webhook** screens):
  - Send a custom sender and message, or tap **Send Demo** for an instant synthetic test event (`event: "webhook.test"`).
  - Shows HTTP status code, response latency in ms, and error details without sending a real SMS.
- **In-App Webhook Guide**:
  - Covers HTTP method, headers, retry rules, and `event_id` deduplication.
  - Copyable JSON payload previews for both **SMS Event** and **Test Event**.
  - Step-by-step **Custom Key Auth** instructions.
  - Copyable receiver code snippets for **JavaScript**, **React.js**, **Node.js**, **Python**, and **PHP**.

### 5. Local Rule-Based Filtering Engine
- Priority-ordered rules with Enable/Disable switches.
- **`ALL` (AND)** and **`ANY` (OR)** condition combinators.
- **Allow** and **Block** actions (when no rules exist, all incoming SMS are allowed).
- Supported condition types:
  - Sender allowlist and blocklist (comma-separated)
  - Sender equals, contains, starts with, and ends with
  - Message contains and excludes
  - Case-sensitive toggle
  - Safe regex matching with nested-quantifier protection
- Built-in **Rule Tester** to check how rules handle a sample sender and message before live traffic runs.

### 6. Persistent Sequential FIFO Queue
- Local **Room** storage with strictly increasing `sequence_number` ordering.
- Process-wide mutex ensures only one HTTP request runs at a time in FIFO order.
- Filter tabs (**All**, **Pending**, **Retrying**, **Delivered**, **Failed**) and search by ID or sender.
- Tap any item to inspect metadata, formatted JSON payload, attempt history, **Send Now**, **Retry**, and **Delete**.
- Quick actions for **Pause / Resume Queue**, **Retry All Failed**, and **Clear Delivered**.
- Exponential retry backoff (`5s` base interval configurable in Settings, up to `15m`) on transient failures (`429` honoring `Retry-After`, `5xx`, timeout, offline, DNS, TLS).
- Permanent `4xx` errors (except `429`) mark the item as `FAILED` and continue to the next queued event.
- Interrupted `SENDING` items recover automatically on app start and after device reboot (`BootReceiver`).

### 7. Delivery Logs and Export
- Searchable history of delivery attempts with status and date filters.
- Optional **Mask Senders** toggle to hide digits in logs.
- Export logs to **CSV** and **JSON** via the system Storage Access Framework (no broad storage permission required).
- Message bodies, `Authorization` headers, and secret values are never stored in logs.
- Delete individual logs or clear all logs without affecting the queue.

### 8. Dashboard, Monitoring, Settings, and UI
- **Dashboard**: live status badge, 2x2 counters (*Received*, *Delivered*, *Pending*, *Failed*), network and last delivery card, active event indicator, **Test** and **Pause** buttons, and quick tiles (*Queue*, *Inbox*, *Webhook*, *Logs*).
- **Onboarding**: 3-slide setup flow with optional `RECEIVE_SMS` and `POST_NOTIFICATIONS` prompts plus forwarding consent.
- **Background Monitoring**: `BroadcastReceiver` and `WorkManager` by default, with an optional user-enabled `dataSync` **Foreground Service** notification.
- **Appearance**: **Violet and Teal glassmorphism** theme with **Light**, **Dark**, and **System** modes, optional Material You dynamic color (Android 12+), bundled **Inter** and **JetBrains Mono** fonts, edge-to-edge glass bars, and adaptive `NavigationBar` (phones) / `NavigationRail` (tablets and foldables).
- **Data Safety**: revoke consent anytime, clear all app data (queue, logs, rules, webhook settings), and `android:allowBackup="false"`.

---

## How It Works

```mermaid
flowchart TD
    A[Incoming SIM SMS] -->|SmsReceiver| B[Merge PDUs and SHA-256 Dedup]
    B --> C{Consent and Filter Rules}
    C -->|Blocked| X[Ignored]
    C -->|Allowed| D[(Room FIFO Queue<br/>sequence_number)]

    M[Previous SMS Inbox<br/>Opt-In READ_SMS] -->|Single or Multi-Select<br/>Oldest First| D

    D -->|WorkManager and Mutex<br/>1 Event at a Time| E[OkHttp POST Client]
    E -->|SSRF and TLS Check| F[Your Webhook or n8n]

    F -->|HTTP 200 to 299| G[Mark DELIVERED<br/>Advance Next]
    F -->|429, 5xx, Timeout, Offline| H[RETRY_WAIT<br/>Backoff up to 15m]
    H --> D
    F -->|Permanent 4xx or 3xx| I[Mark FAILED<br/>Advance Next]

    G --> L[(Sanitized Delivery Logs)]
    H --> L
    I --> L
```

1. **Capture**: An authorized incoming SMS, or messages selected in **Previous SMS**, is deduplicated with a SHA-256 hash.
2. **Filter**: Incoming SMS pass through your priority-ordered filter rules. Manual selections from Previous SMS go straight into the queue.
3. **Queue**: Each accepted event receives a monotonic `sequence_number` and is persisted locally in Room so nothing is lost offline or across reboots.
4. **Deliver One by One**: `WorkManager` sends the oldest active event first behind a mutex as an HTTP `POST` request with JSON and `X-SMS-Bridge-Event-ID`.
5. **Retry or Advance**: `2xx` marks the event delivered and moves on. Transient errors retry with exponential backoff while preserving order. Permanent `4xx` errors mark that item failed so the queue keeps moving.
6. **Audit**: Only delivery metadata (ID, sender or masked sender, timestamp, HTTP status, latency, error summary) is saved in Delivery Logs.

---

## How to Setup the App

1. **Complete Onboarding**
   - Swipe through the 3 setup slides.
   - Optionally grant **Receive SMS** and **Notifications** (if you plan to use the Foreground Service notification).
   - Check **Allow Forwarding** and tap **Get Started**. All permissions and consent toggles can be changed later in Settings.

2. **Configure Your Webhook URL**
   - Open **Webhook** from Home or Settings.
   - Enter your **HTTPS `POST` URL**, or use **Paste** / **Scan QR**.
   - For local testing on `http://192.168.x.x` or `localhost`, enable **Allow LAN URLs**.
   - Adjust **Timeout** if your endpoint needs more than `15s`.

   Supported QR code formats:
   - Plain URL: `https://example.com/webhook`
   - Strict v1 JSON:
     ```json
     {
       "version": 1,
       "url": "https://example.com/webhook",
       "method": "POST"
     }
     ```

3. **Set Up Secure Authentication (Recommended)**
   - In **Webhook**, turn on **Auth Header**.
   - Pick **`API Key`** (`X-API-Key`), **`Bearer`** (`Authorization`), or **`Custom`**.
   - Tap **Generate** to create a 256-bit secret key, tap **Copy Key**, and store the same value on your server or n8n workflow as `WEBHOOK_SECRET`.
   - Tap **Save**.

4. **Test the Connection**
   - Tap **Test** on **Webhook** or **Home**.
   - Tap **Send Demo**, or enter a custom sender and message and tap **Send**.
   - Confirm your server replies with HTTP `200` to `299`.

5. **Add Filter Rules (Optional)**
   - Go to **Settings > Filters** and tap **+** to filter by sender or message text.
   - Check your rules with the built-in **Rule Tester**.

6. **Forward Past Messages (Optional)**
   - Open **Inbox** from Home or **Settings > Previous SMS**.
   - Tap **Allow Access** when prompted for `READ_SMS`.
   - Tap any sender to view their thread, or long-press / tap the checklist icon to multi-select messages across senders and queue them to send one by one.

7. **Background Monitoring (Optional)**
   - By default, SMS Bridge uses `BroadcastReceiver` and `WorkManager` with no persistent notification.
   - If your device restricts background jobs aggressively, enable **Settings > Foreground Service**.

---

## Webhook Specification

Every request is an HTTP **`POST`** with a UTF-8 JSON body.

### Headers

| Header | Value |
| :--- | :--- |
| `Content-Type` | `application/json; charset=utf-8` |
| `Accept` | `application/json` |
| `User-Agent` | `SMS-Bridge-Android/1.0` |
| `X-SMS-Bridge-Event-ID` | Unique event ID (unchanged across retries for deduplication) |
| `X-API-Key` / `Authorization` | Optional, configured under **Webhook > Auth Header** |

### Incoming SMS Payload (`sms.received`)

```json
{
  "event": "sms.received",
  "event_id": "550e8400-e29b-41d4-a716-446655440000",
  "sender": "+15551234567",
  "message": "Your verification code is 123456",
  "received_at": "2026-12-27T08:30:00Z",
  "sim_slot": 1,
  "device": {
    "platform": "android",
    "app": "SMS Bridge"
  }
}
```

### Test Event Payload (`webhook.test`)

```json
{
  "event": "webhook.test",
  "event_id": "test-550e8400-e29b-41d4-a716-446655440000",
  "test": true,
  "sender": "+15550199",
  "message": "SMS Bridge demo test event.",
  "sent_at": "2026-12-27T08:30:00Z",
  "device": {
    "platform": "android",
    "app": "SMS Bridge"
  }
}
```

### Response and Retry Matrix

| Outcome | Queue Status | Advances Queue? |
| :--- | :--- | :--- |
| **HTTP `200` to `299`** | `DELIVERED` | Yes |
| **HTTP `429`**, **`5xx`**, timeout, offline, DNS, TLS | `RETRY_WAIT` (backoff `5s` to `15m`, honors `Retry-After`) | No (preserves order) |
| **HTTP `3xx`** (redirect) | `FAILED` (blocked for security) | Yes |
| **HTTP `4xx`** (except `429`) | `FAILED` | Yes |

> **Idempotency**: Always deduplicate incoming requests by `event_id` (or `X-SMS-Bridge-Event-ID`). If a connection drops right after your server accepts a request, SMS Bridge retries with the same `event_id`.

---

## Receiver Setup by Language

Every example checks `X-API-Key` against `WEBHOOK_SECRET` with timing-safe comparison, deduplicates by `event_id`, and returns HTTP `200` on success.

> Quick smoke test using `cURL`:
> ```bash
> curl -i -X POST https://your-domain.com/webhook \
>   -H "Content-Type: application/json" \
>   -H "X-API-Key: your_key" \
>   -H "X-SMS-Bridge-Event-ID: test-001" \
>   -d '{"event":"webhook.test","event_id":"test-001","test":true,"sender":"+15550199","message":"Hello from curl","sent_at":"2026-12-27T08:30:00Z","device":{"platform":"android","app":"SMS Bridge"}}'
> ```

### Before You Start (All Languages)
1. Open **SMS Bridge > Webhook > Auth Header**, choose **API Key** (`X-API-Key`), tap **Generate**, and tap **Copy Key**.
2. Use that exact value as `WEBHOOK_SECRET` on your server.
3. For local testing on your LAN (`http://192.168.x.x`), enable **Allow LAN URLs** in SMS Bridge **Webhook** settings, or expose your local server with HTTPS (for example via Cloudflare Tunnel or ngrok).

<details>
<summary><strong>1. JavaScript (Zero-Dependency Node.js <code>http</code>)</strong></summary>

**Setup Steps:**
1. Make sure **Node.js 18+** is installed.
2. Create a folder and initialize ES modules:
   ```bash
   mkdir sms-webhook && cd sms-webhook
   npm init -y
   npm pkg set type=module
   ```
3. Save the code below as `webhook.js`.
4. Set `WEBHOOK_SECRET` and start the server:
   - macOS / Linux:
     ```bash
     WEBHOOK_SECRET=your_key node webhook.js
     ```
   - Windows (PowerShell):
     ```powershell
     $env:WEBHOOK_SECRET="your_key"
     node webhook.js
     ```
5. Use `http://<your-ip>:3000/webhook` (or your HTTPS tunnel URL) in SMS Bridge.

```javascript
// webhook.js
import http from "node:http";
import { timingSafeEqual } from "node:crypto";

const SECRET = process.env.WEBHOOK_SECRET || "";
const seen = new Set();

function isValidKey(received) {
  if (!SECRET || !received) return false;
  const a = Buffer.from(received);
  const b = Buffer.from(SECRET);
  return a.length === b.length && timingSafeEqual(a, b);
}

http.createServer((req, res) => {
  if (req.method !== "POST" || req.url !== "/webhook") {
    return res.writeHead(404).end();
  }
  if (!isValidKey(req.headers["x-api-key"])) {
    return res.writeHead(401).end();
  }

  let body = "";
  req.on("data", (chunk) => (body += chunk));
  req.on("end", () => {
    try {
      const data = JSON.parse(body);
      if (data.event_id && seen.has(data.event_id)) {
        return res.writeHead(200).end();
      }
      if (data.event_id) seen.add(data.event_id);

      console.log(data.event, data.sender, data.message);
      res.writeHead(200, { "Content-Type": "application/json" });
      res.end(JSON.stringify({ ok: true }));
    } catch {
      res.writeHead(400).end();
    }
  });
}).listen(3000, () => console.log("Listening on :3000/webhook"));
```
</details>

<details>
<summary><strong>2. Node.js (Express)</strong></summary>

**Setup Steps:**
1. Create a folder, initialize npm, enable ES modules, and install Express:
   ```bash
   mkdir sms-express && cd sms-express
   npm init -y
   npm pkg set type=module
   npm install express
   ```
2. Save the code below as `server.js`.
3. Replace the in-memory `seen` `Set` with Redis or your database for production so duplicates are still ignored after restarts.
4. Set `WEBHOOK_SECRET` and run the server:
   - macOS / Linux:
     ```bash
     WEBHOOK_SECRET=your_key node server.js
     ```
   - Windows (PowerShell):
     ```powershell
     $env:WEBHOOK_SECRET="your_key"
     node server.js
     ```
5. Use `http://<your-ip>:3000/webhook` (or your HTTPS domain / tunnel URL) in SMS Bridge.

```javascript
// server.js
import express from "express";
import { timingSafeEqual } from "node:crypto";

const app = express();
app.use(express.json());

const SECRET = process.env.WEBHOOK_SECRET || "";
const seen = new Set(); // Replace with Redis or a database in production

function verifyKey(req, res, next) {
  const key = req.headers["x-api-key"] || "";
  const a = Buffer.from(key);
  const b = Buffer.from(SECRET);
  if (!SECRET || a.length !== b.length || !timingSafeEqual(a, b)) {
    return res.status(401).json({ error: "Unauthorized" });
  }
  next();
}

app.post("/webhook", verifyKey, (req, res) => {
  const { event, event_id, sender, message, received_at, sim_slot } = req.body;
  if (!event_id) return res.status(400).json({ error: "Missing event_id" });

  if (seen.has(event_id)) return res.sendStatus(200);
  seen.add(event_id);

  console.log({ event, event_id, sender, message, received_at, sim_slot });
  res.status(200).json({ ok: true });
});

app.listen(3000, () => console.log("Listening on :3000/webhook"));
```
</details>

<details>
<summary><strong>3. React.js / Next.js (App Router and Live Feed Component)</strong></summary>

**Setup Steps:**
1. Create a Next.js app (or open an existing one):
   ```bash
   npx create-next-app@latest sms-hook
   cd sms-hook
   ```
   Choose **App Router** when prompted.
2. Add your secret key to `.env.local` in the project root:
   ```env
   WEBHOOK_SECRET=your_key
   ```
   Do not prefix it with `NEXT_PUBLIC_`, so the secret stays server-side only.
3. Create the API route at `app/api/webhook/route.js` (or `src/app/api/webhook/route.js` if you enabled `src/`).
4. Create `components/SmsFeed.jsx` and render `<SmsFeed />` inside `app/page.js`.
5. Start the app locally (or deploy to Vercel / another host and set `WEBHOOK_SECRET` in the host environment variables):
   ```bash
   npm run dev
   ```
6. Use `https://your-domain.com/api/webhook` (or `http://<your-ip>:3000/api/webhook` for LAN testing) in SMS Bridge.

> **Note:** In serverless hosts, in-memory arrays reset between cold starts. Store incoming events in a database (such as PostgreSQL, Supabase, or MongoDB) for production use.

```javascript
// app/api/webhook/route.js
import { timingSafeEqual } from "node:crypto";

const messages = []; // Replace with a database in production
const seen = new Set();

function verifyKey(req) {
  const expected = process.env.WEBHOOK_SECRET || "";
  const actual = req.headers.get("x-api-key") || "";
  if (!expected || actual.length !== expected.length) return false;
  return timingSafeEqual(Buffer.from(actual), Buffer.from(expected));
}

export async function POST(req) {
  if (!verifyKey(req)) return new Response(null, { status: 401 });

  const data = await req.json();
  if (!data?.event_id) return new Response(null, { status: 400 });

  if (!seen.has(data.event_id)) {
    seen.add(data.event_id);
    messages.unshift(data);
  }
  return Response.json({ ok: true });
}

export async function GET() {
  return Response.json(messages);
}
```

```jsx
// components/SmsFeed.jsx
"use client";
import { useEffect, useState } from "react";

export default function SmsFeed() {
  const [items, setItems] = useState([]);

  useEffect(() => {
    const load = () =>
      fetch("/api/webhook").then((r) => r.json()).then(setItems);
    load();
    const id = setInterval(load, 5000);
    return () => clearInterval(id);
  }, []);

  return (
    <ul>
      {items.map((m) => (
        <li key={m.event_id}>
          <strong>{m.sender}</strong>: {m.message}
        </li>
      ))}
    </ul>
  );
}
```
</details>

<details>
<summary><strong>4. Python (FastAPI)</strong></summary>

**Setup Steps:**
1. Make sure **Python 3.10+** is installed, then create a virtual environment:
   ```bash
   mkdir sms-fastapi && cd sms-fastapi
   python -m venv .venv
   ```
   Activate it:
   - macOS / Linux: `source .venv/bin/activate`
   - Windows (PowerShell): `.venv\Scripts\Activate.ps1`
2. Install dependencies:
   ```bash
   pip install fastapi uvicorn
   ```
3. Save the code below as `app.py`.
4. Set `WEBHOOK_SECRET` and start Uvicorn:
   - macOS / Linux:
     ```bash
     WEBHOOK_SECRET=your_key uvicorn app:app --host 0.0.0.0 --port 8000
     ```
   - Windows (PowerShell):
     ```powershell
     $env:WEBHOOK_SECRET="your_key"
     uvicorn app:app --host 0.0.0.0 --port 8000
     ```
5. Use `http://<your-ip>:8000/webhook` (or your HTTPS domain / tunnel URL) in SMS Bridge.

```python
# app.py
import hmac
import os
from fastapi import FastAPI, HTTPException, Request, Response

app = FastAPI()
SECRET = os.environ.get("WEBHOOK_SECRET", "")
seen = set()

@app.post("/webhook")
async def webhook(req: Request):
    key = req.headers.get("x-api-key", "")
    if not SECRET or not hmac.compare_digest(key, SECRET):
        raise HTTPException(status_code=401, detail="Unauthorized")

    data = await req.json()
    event_id = data.get("event_id")
    if not event_id:
        raise HTTPException(status_code=400, detail="Missing event_id")

    if event_id in seen:
        return Response(status_code=200)
    seen.add(event_id)

    print(data.get("event"), data.get("sender"), data.get("message"))
    return {"ok": True}
```
</details>

<details>
<summary><strong>5. Python (Flask)</strong></summary>

**Setup Steps:**
1. Create and activate a virtual environment:
   ```bash
   mkdir sms-flask && cd sms-flask
   python -m venv .venv
   ```
   - macOS / Linux: `source .venv/bin/activate`
   - Windows (PowerShell): `.venv\Scripts\Activate.ps1`
2. Install Flask (and `gunicorn` for production hosting on Linux):
   ```bash
   pip install flask gunicorn
   ```
3. Save the code below as `app.py`.
4. Set `WEBHOOK_SECRET` and run the server:
   - macOS / Linux:
     ```bash
     WEBHOOK_SECRET=your_key flask --app app run --host 0.0.0.0 --port 5000
     ```
   - Windows (PowerShell):
     ```powershell
     $env:WEBHOOK_SECRET="your_key"
     flask --app app run --host 0.0.0.0 --port 5000
     ```
   - Production (Linux):
     ```bash
     WEBHOOK_SECRET=your_key gunicorn -w 2 -b 0.0.0.0:5000 app:app
     ```
5. Use `http://<your-ip>:5000/webhook` (or your HTTPS domain / tunnel URL) in SMS Bridge.

```python
# app.py
import hmac
import os
from flask import Flask, jsonify, request

app = Flask(__name__)
SECRET = os.environ.get("WEBHOOK_SECRET", "")
seen = set()

@app.post("/webhook")
def webhook():
    key = request.headers.get("X-API-Key", "")
    if not SECRET or not hmac.compare_digest(key, SECRET):
        return jsonify({"error": "Unauthorized"}), 401

    data = request.get_json(silent=True) or {}
    event_id = data.get("event_id")
    if not event_id:
        return jsonify({"error": "Missing event_id"}), 400

    if event_id not in seen:
        seen.add(event_id)
        print(data.get("event"), data.get("sender"), data.get("message"))

    return jsonify({"ok": True}), 200
```
</details>

<details>
<summary><strong>6. PHP (Plain)</strong></summary>

**Setup Steps:**
1. Make sure **PHP 8.0+** is installed.
2. Create a folder and save the code below as `webhook.php`.
3. Set `WEBHOOK_SECRET` and start the built-in PHP server (or place `webhook.php` behind Nginx / Apache with HTTPS for production):
   - macOS / Linux:
     ```bash
     WEBHOOK_SECRET=your_key php -S 0.0.0.0:8080 webhook.php
     ```
   - Windows (PowerShell):
     ```powershell
     $env:WEBHOOK_SECRET="your_key"
     php -S 0.0.0.0:8080 webhook.php
     ```
4. For Apache/Nginx production hosting, set `WEBHOOK_SECRET` in your server environment or PHP-FPM pool config.
5. Use `http://<your-ip>:8080/webhook.php` (or `https://your-domain.com/webhook.php`) in SMS Bridge.

```php
<?php
// webhook.php
header("Content-Type: application/json");

if ($_SERVER["REQUEST_METHOD"] !== "POST") {
    http_response_code(405);
    exit;
}

$secret = getenv("WEBHOOK_SECRET") ?: "";
$key = $_SERVER["HTTP_X_API_KEY"] ?? "";
if (!$secret || !hash_equals($secret, $key)) {
    http_response_code(401);
    echo json_encode(["error" => "Unauthorized"]);
    exit;
}

$data = json_decode(file_get_contents("php://input"), true);
if (!is_array($data) || empty($data["event_id"])) {
    http_response_code(400);
    echo json_encode(["error" => "Invalid payload"]);
    exit;
}

// Persist $data["event_id"], $data["sender"], $data["message"] (deduplicate by event_id)
http_response_code(200);
echo json_encode(["ok" => true]);
```
</details>

<details>
<summary><strong>7. PHP (Laravel)</strong></summary>

**Setup Steps:**
1. Open your Laravel project (or create one):
   ```bash
   composer create-project laravel/laravel sms-laravel
   cd sms-laravel
   ```
   On Laravel 11+, enable API routes if `routes/api.php` does not exist yet:
   ```bash
   php artisan install:api
   ```
2. Add your secret key to `.env`:
   ```env
   WEBHOOK_SECRET=your_key
   ```
3. Add this entry to `config/services.php` so it keeps working after `php artisan config:cache`:
   ```php
   'sms_bridge' => [
       'secret' => env('WEBHOOK_SECRET', ''),
   ],
   ```
4. Paste the route below into `routes/api.php`.
5. Make sure a cache driver is configured (for example `CACHE_STORE=database` or `redis`) so `Cache::add(...)` persists across requests for deduplication.
6. Clear cached config and run the server (or deploy behind Nginx / Apache with HTTPS):
   ```bash
   php artisan config:clear
   php artisan serve --host=0.0.0.0 --port=8000
   ```
7. Use `https://your-domain.com/api/webhook` (or `http://<your-ip>:8000/api/webhook` for LAN testing) in SMS Bridge.

```php
// routes/api.php
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Route;

Route::post('/webhook', function (Request $request) {
    $expected = config('services.sms_bridge.secret', env('WEBHOOK_SECRET', ''));
    $actual = (string) $request->header('X-API-Key', '');

    if ($expected === '' || !hash_equals($expected, $actual)) {
        return response()->json(['error' => 'Unauthorized'], 401);
    }

    $eventId = $request->input('event_id');
    if (!$eventId) {
        return response()->json(['error' => 'Missing event_id'], 400);
    }

    // Deduplicate for 24 hours
    if (!Cache::add("sms_bridge:{$eventId}", true, now()->addDay())) {
        return response()->json(['ok' => true, 'duplicate' => true]);
    }

    Log::info('SMS Bridge event', $request->only(['event', 'event_id', 'sender', 'received_at', 'sim_slot']));
    return response()->json(['ok' => true]);
});
```
</details>

<details>
<summary><strong>8. Go (<code>net/http</code>)</strong></summary>

**Setup Steps:**
1. Make sure **Go 1.21+** is installed.
2. Create a folder and initialize the Go module:
   ```bash
   mkdir sms-go && cd sms-go
   go mod init sms-go
   ```
3. Save the code below as `main.go`.
4. Set `WEBHOOK_SECRET` and run it:
   - macOS / Linux:
     ```bash
     WEBHOOK_SECRET=your_key go run main.go
     ```
   - Windows (PowerShell):
     ```powershell
     $env:WEBHOOK_SECRET="your_key"
     go run main.go
     ```
5. To deploy a compiled binary on a server:
   ```bash
   go build -o sms-webhook main.go
   WEBHOOK_SECRET=your_key ./sms-webhook
   ```
6. Use `http://<your-ip>:8080/webhook` (or your HTTPS reverse proxy URL) in SMS Bridge.

```go
// main.go
package main

import (
	"crypto/subtle"
	"encoding/json"
	"log"
	"net/http"
	"os"
	"sync"
)

type SmsEvent struct {
	Event      string `json:"event"`
	EventID    string `json:"event_id"`
	Sender     string `json:"sender"`
	Message    string `json:"message"`
	ReceivedAt string `json:"received_at"`
	SimSlot    *int   `json:"sim_slot"`
}

var (
	secret = os.Getenv("WEBHOOK_SECRET")
	mu     sync.Mutex
	seen   = map[string]bool{}
)

func main() {
	http.HandleFunc("/webhook", func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost {
			http.Error(w, "Method not allowed", http.StatusMethodNotAllowed)
			return
		}
		key := r.Header.Get("X-API-Key")
		if secret == "" || subtle.ConstantTimeCompare([]byte(key), []byte(secret)) != 1 {
			http.Error(w, "Unauthorized", http.StatusUnauthorized)
			return
		}

		var ev SmsEvent
		if err := json.NewDecoder(r.Body).Decode(&ev); err != nil || ev.EventID == "" {
			http.Error(w, "Invalid payload", http.StatusBadRequest)
			return
		}

		mu.Lock()
		dup := seen[ev.EventID]
		seen[ev.EventID] = true
		mu.Unlock()

		if !dup {
			log.Printf("%s from %s: %s", ev.Event, ev.Sender, ev.Message)
		}

		w.Header().Set("Content-Type", "application/json")
		w.WriteHeader(http.StatusOK)
		_, _ = w.Write([]byte(`{"ok":true}`))
	})

	log.Println("Listening on :8080/webhook")
	log.Fatal(http.ListenAndServe(":8080", nil))
}
```
</details>

### Connect and Verify Your Receiver
1. Make sure your server is reachable from your phone (public HTTPS domain, tunnel URL, or local IP with **Allow LAN URLs** turned on).
2. In **SMS Bridge > Webhook**, enter your endpoint URL (for example `https://your-domain.com/webhook`).
3. Turn on **Auth Header**, select **API Key** (`X-API-Key`), and paste the same secret used for `WEBHOOK_SECRET`.
4. Tap **Save**, then tap **Test > Send Demo**.
5. Confirm:
   - Matching key returns **HTTP `200`**.
   - Wrong or missing key returns **HTTP `401`**.
   - Sending the same `event_id` twice is processed only once and returns **HTTP `200`**.


---

## n8n Setup Guide

SMS Bridge works with both **n8n Cloud** and **self-hosted n8n** so you can route SMS into Telegram, Slack, Discord, Google Sheets, Notion, Email, databases, or any API.

### Step 1: Create the Webhook Node in n8n
1. Open n8n and click **New Workflow**.
2. Add a **Webhook** trigger node with:
   - **HTTP Method**: `POST`
   - **Path**: `sms-bridge`
   - **Authentication**: `Header Auth`
     - Create a **Header Auth** credential:
       - **Name**: `X-API-Key`
       - **Value**: Paste the key generated in **SMS Bridge > Webhook > Auth Header > Generate / Copy Key**
   - **Respond**: `Immediately` (returns HTTP `200` quickly so SMS Bridge moves on without timeouts)
   - **Response Code**: `200`

### Step 2: Copy the Webhook URL
- For quick testing while **Listen for test event** is active, use the **Test URL** (`.../webhook-test/sms-bridge`).
- For live forwarding, set the workflow to **Active** and copy the **Production URL** (`.../webhook/sms-bridge`).

> **Self-hosted local n8n**: If your URL is `http://192.168.x.x:5678/webhook/sms-bridge`, turn on **Allow LAN URLs** in SMS Bridge **Webhook** settings, or expose n8n over HTTPS (for example via Cloudflare Tunnel, Nginx, or Caddy).

### Step 3: Connect and Test from SMS Bridge
1. In **SMS Bridge > Webhook**, paste the n8n Webhook URL.
2. Enable **Auth Header**, choose **API Key**, and paste the exact same key from your n8n Header Auth credential.
3. Tap **Save**, then tap **Test > Send Demo** (or send a custom sender and message).
4. Confirm the payload appears in n8n and SMS Bridge receives HTTP `200`.

### Step 4: Access SMS Fields in n8n Nodes
In n8n, the JSON body from SMS Bridge lives under `$json.body`:

| Field | n8n Expression |
| :--- | :--- |
| Event type (`sms.received` / `webhook.test`) | `{{ $json.body.event }}` |
| Unique event ID (for deduplication) | `{{ $json.body.event_id }}` |
| Sender number or name | `{{ $json.body.sender }}` |
| SMS body text | `{{ $json.body.message }}` |
| Received timestamp (ISO UTC) | `{{ $json.body.received_at ?? $json.body.sent_at }}` |
| SIM slot (`1`, `2`, or `null`) | `{{ $json.body.sim_slot }}` |

### Step 5: Recommended Workflow Pattern
```text
[Webhook POST]
  -> [IF: event == "sms.received"]         (skip webhook.test pings)
  -> [Lookup event_id in Data Table / DB]  (deduplicate retries)
  -> [IF: not seen yet]
       -> [Save event_id]
       -> [Send to Telegram / Slack / Google Sheets / Email / API]
```

### Starter Workflow JSON (n8n)
Import this in n8n via **Workflow menu > Import from File / Paste JSON**, attach your **Header Auth** credential, and connect your destination node:

```json
{
  "name": "SMS Bridge Receiver",
  "nodes": [
    {
      "parameters": {
        "httpMethod": "POST",
        "path": "sms-bridge",
        "authentication": "headerAuth",
        "responseMode": "onReceived",
        "options": {}
      },
      "id": "sms-bridge-webhook",
      "name": "SMS Bridge Webhook",
      "type": "n8n-nodes-base.webhook",
      "typeVersion": 2,
      "position": [240, 300]
    },
    {
      "parameters": {
        "conditions": {
          "string": [
            {
              "value1": "={{ $json.body.event }}",
              "operation": "equals",
              "value2": "sms.received"
            }
          ]
        }
      },
      "id": "filter-real-sms",
      "name": "Only Real SMS",
      "type": "n8n-nodes-base.if",
      "typeVersion": 2,
      "position": [480, 300]
    },
    {
      "parameters": {
        "assignments": {
          "assignments": [
            { "name": "event_id", "value": "={{ $json.body.event_id }}", "type": "string" },
            { "name": "sender", "value": "={{ $json.body.sender }}", "type": "string" },
            { "name": "message", "value": "={{ $json.body.message }}", "type": "string" },
            { "name": "received_at", "value": "={{ $json.body.received_at }}", "type": "string" },
            { "name": "sim_slot", "value": "={{ $json.body.sim_slot }}", "type": "number" }
          ]
        },
        "options": {}
      },
      "id": "format-sms",
      "name": "Format SMS Fields",
      "type": "n8n-nodes-base.set",
      "typeVersion": 3.4,
      "position": [720, 280]
    }
  ],
  "connections": {
    "SMS Bridge Webhook": {
      "main": [[{ "node": "Only Real SMS", "type": "main", "index": 0 }]]
    },
    "Only Real SMS": {
      "main": [[{ "node": "Format SMS Fields", "type": "main", "index": 0 }]]
    }
  },
  "active": false
}
```

---

## Architecture

```text
app/src/main/java/com/mohatamim/smsbridge/
|-- core/        # Constants, network monitor, SHA-256 hashing, privacy/time/export utilities
|-- data/        # Room database (v2), DAOs, DataStore preferences, inbox reader, repository
|-- di/          # Hilt SingletonComponent modules and providers
|-- filtering/   # FilterEngine, FilterEvaluator, RegexValidator, codec
|-- queue/       # QueueCoordinator, QueueProcessorWorker, QueueWorkScheduler, RetryPolicy
|-- receiver/    # SmsReceiver (incoming SIM SMS), BootReceiver (recovery)
|-- scanner/     # QrConfigParser, CameraX and ML Kit QrScannerView
|-- service/     # MonitoringService (optional FGS), ServiceController
|-- ui/          # Theme, glass components, navigation, onboarding, dashboard, queue, logs,
|                # inbox, webhook config, webhook guide, filters, settings, about
`-- webhook/     # WebhookClient (OkHttp), WebhookValidator, payload models
```

## Tech Stack

| Layer | Libraries and Versions |
| :--- | :--- |
| **Language and Build** | Kotlin `2.4.21`, AGP `9.1.1`, KSP `2.3.14`, Gradle Kotlin DSL |
| **UI** | Jetpack Compose (BOM `2026.06.01`), Material 3, Navigation Compose `2.8.9`, Splashscreen `1.0.1` |
| **DI and Async** | Hilt `2.59.2`, Kotlin Coroutines `1.10.2` |
| **Storage and Jobs** | Room `2.7.0`, DataStore Preferences `1.1.7`, WorkManager `2.10.0` |
| **Networking and Serialization** | OkHttp `4.10.0`, Kotlinx Serialization JSON `1.8.1` |
| **QR Scanning** | CameraX `1.5.0`, ML Kit Barcode Scanning `17.3.0` |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1`, MockWebServer `4.10.0`, Compose UI Test, Coroutines Test |

## Permissions and Privacy

| Permission | Purpose | When Requested |
| :--- | :--- | :--- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Deliver webhook POST requests and detect connectivity | Install-time |
| `RECEIVE_SMS` | Listen for authorized incoming SIM SMS events | Onboarding or Settings |
| `READ_SMS` | Browse past SMS grouped by sender for manual forwarding | Only when opening **Previous SMS** |
| `CAMERA` | Scan webhook configuration QR codes | Only when tapping **Scan QR** |
| `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_DATA_SYNC` | Optional persistent monitoring notification | Only when enabling Foreground Service |
| `RECEIVE_BOOT_COMPLETED` | Recover interrupted queued items after device reboot | Install-time |

- **No cloud relay, ads, or analytics**: SMS go directly from your device to your configured endpoint.
- **Backup disabled** (`android:allowBackup="false"`): local queues and webhook credentials are not uploaded to cloud backups.
- **Android and Google Play notes**: `RECEIVE_SMS` and `READ_SMS` are restricted permissions subject to Google Play policy review. Background delivery may be delayed by Doze mode, OEM battery rules, or force-stop.

---

## Building and Testing

### Prerequisites
- **Android Studio** (latest stable supporting AGP `9.1.1`)
- **JDK 11+** (JDK 17+ recommended)
- **Android SDK** with Platform API 37

### Commands

```bash
# Clone the repository
git clone https://github.com/<your-username>/<your-repo>.git
cd <your-repo>

# Build the app
./gradlew :app:build

# Run unit and Robolectric tests
./gradlew :app:test
```

### Physical Device Testing Checklist
Automated JVM/Robolectric tests do not emulate carrier radios or cameras. Before production use:
1. Verify `RECEIVE_SMS` grant and revoke flows on Android 8 through 15+.
2. Test single-part and multipart SMS on both SIM slots of a dual-SIM device.
3. Toggle Airplane Mode to verify offline FIFO queueing and sequential delivery on reconnect.
4. Open **Previous SMS**, confirm the on-demand `READ_SMS` prompt, test sender grouping, and test multi-select queueing.
5. Verify QR scanning (plain HTTPS URL and v1 JSON payload), custom key auth (`401` on mismatch, `200` on match), and n8n webhook delivery.

---

## GitHub Setup

### 1. Check `.gitignore` Before Committing
Make sure local build artifacts and secret files are ignored:

```gitignore
local.properties
.env
*.jks
.gradle
/build
.android-preview/
```

Do not commit `.env`, `local.properties`, or signing keystores (`*.jks`).

### 2. Initialize Git and First Commit

```bash
git init -b main
git status
git add .
git commit -m "feat: initial commit for SMS Bridge"
```

### 3. Create and Push Repository

**Option A: GitHub CLI (`gh`)**

```bash
gh repo create sms-bridge --public --source=. --remote=origin --push
```

**Option B: Manual Remote**

Create an empty repository at [github.com/new](https://github.com/new) (without initializing a README or `.gitignore`), then run:

```bash
git remote add origin https://github.com/<your-username>/sms-bridge.git
git push -u origin main
```

### 4. Push Future Updates

```bash
git status
git add .
git commit -m "chore: update SMS Bridge"
git push
```

### 5. Optional Release Signing Secrets (GitHub Actions)
If building signed APKs or AABs in CI, add these secrets under **Repository Settings > Secrets and variables > Actions** matching `app/build.gradle.kts`:

| Secret Name | Description |
| :--- | :--- |
| `KEYSTORE_PATH` | Path where your CI workflow writes the decoded upload keystore (`*.jks`) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Upload key password |

---

## Contributing

1. Fork the repository
2. Create a branch: `git checkout -b feat/my-change`
3. Run tests before pushing: `./gradlew :app:test`
4. Commit and open a Pull Request

## Acknowledgments

Special thanks to **[Google AI Studio](https://aistudio.google.com/)** for assisting in building and accelerating the development of SMS Bridge.

## License and Author

Developed by **Mohatamim**  
Built with [Google AI Studio](https://aistudio.google.com/)  
`© 2026 Mohatamim. All rights reserved.`
