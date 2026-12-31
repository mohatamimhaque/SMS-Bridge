package com.mohatamim.smsbridge.ui.guide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.navigationBarsPadding
import com.mohatamim.smsbridge.ui.components.BridgeCard
import com.mohatamim.smsbridge.ui.components.GlassTopBar
import com.mohatamim.smsbridge.ui.components.KeyValueRow
import com.mohatamim.smsbridge.ui.components.StatusBadge
import com.mohatamim.smsbridge.ui.components.bridgeChipBorder
import com.mohatamim.smsbridge.ui.components.bridgeChipColors
import com.mohatamim.smsbridge.ui.theme.LocalGlassTokens
import com.mohatamim.smsbridge.ui.theme.LocalSemanticColors
import com.mohatamim.smsbridge.ui.theme.MonoTextStyle
import com.mohatamim.smsbridge.webhook.SmsWebhookPayload
import com.mohatamim.smsbridge.webhook.TestWebhookPayload
import com.mohatamim.smsbridge.webhook.WebhookJson

private enum class PayloadTab(val label: String) {
    SMS("SMS Event"),
    TEST("Test Event")
}

private enum class CodeLang(val label: String, val setupCmd: String, val snippet: String) {
    JAVASCRIPT(
        label = "JavaScript",
        setupCmd = "WEBHOOK_SECRET=your_key node webhook.js",
        snippet = """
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

const server = http.createServer((req, res) => {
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
});

server.listen(3000, () => console.log("Listening on :3000"));
        """.trimIndent()
    ),
    REACT(
        label = "React.js",
        setupCmd = "npx create-next-app@latest sms-hook",
        snippet = """
// Set WEBHOOK_SECRET=your_key in .env.local
// app/api/webhook/route.js
import { timingSafeEqual } from "node:crypto";

const messages = [];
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
        """.trimIndent()
    ),
    NODE(
        label = "Node.js",
        setupCmd = "npm i express && WEBHOOK_SECRET=your_key node server.js",
        snippet = """
import express from "express";
import { timingSafeEqual } from "node:crypto";

const app = express();
app.use(express.json());

const SECRET = process.env.WEBHOOK_SECRET || "";
const seen = new Set();

function auth(req, res, next) {
  const key = req.headers["x-api-key"] || "";
  const a = Buffer.from(key);
  const b = Buffer.from(SECRET);
  if (!SECRET || a.length !== b.length || !timingSafeEqual(a, b)) {
    return res.sendStatus(401);
  }
  next();
}

app.post("/webhook", auth, (req, res) => {
  const { event, event_id, sender, message } = req.body;
  if (seen.has(event_id)) return res.sendStatus(200);
  seen.add(event_id);

  console.log({ event, sender, message });
  res.status(200).json({ ok: true });
});

app.listen(3000, () => console.log("Listening on :3000"));
        """.trimIndent()
    ),
    PYTHON(
        label = "Python",
        setupCmd = "pip install fastapi uvicorn && WEBHOOK_SECRET=your_key uvicorn app:app",
        snippet = """
import hmac, os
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
    if event_id in seen:
        return Response(status_code=200)
    seen.add(event_id)

    print(data.get("event"), data.get("sender"), data.get("message"))
    return {"ok": True}
        """.trimIndent()
    ),
    PHP(
        label = "PHP",
        setupCmd = "WEBHOOK_SECRET=your_key php -S 0.0.0.0:8080 webhook.php",
        snippet = """
<?php
header("Content-Type: application/json");

${'$'}secret = getenv("WEBHOOK_SECRET") ?: "";
${'$'}key = ${'$'}_SERVER["HTTP_X_API_KEY"] ?? "";
if (!${'$'}secret || !hash_equals(${'$'}secret, ${'$'}key)) {
    http_response_code(401);
    echo json_encode(["error" => "Unauthorized"]);
    exit;
}

${'$'}raw = file_get_contents("php://input");
${'$'}data = json_decode(${'$'}raw, true);

if (!is_array(${'$'}data) || empty(${'$'}data["event_id"])) {
    http_response_code(400);
    echo json_encode(["error" => "Invalid payload"]);
    exit;
}

// Save ${'$'}data["event_id"], ${'$'}data["sender"], ${'$'}data["message"]
http_response_code(200);
echo json_encode(["ok" => true]);
        """.trimIndent()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebhookGuideScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val semantic = LocalSemanticColors.current
    val clipboard = LocalClipboardManager.current

    var payloadTab by remember { mutableStateOf(PayloadTab.SMS) }
    var codeLang by remember { mutableStateOf(CodeLang.NODE) }
    var copiedMessage by remember { mutableStateOf<String?>(null) }

    val smsSampleJson = remember {
        WebhookJson.encodePrettyPayload(
            SmsWebhookPayload(
                eventId = "550e8400-e29b-41d4-a716-446655440000",
                sender = "+15551234567",
                message = "Your code is 123456",
                receivedAt = "2026-12-27T08:30:00Z",
                simSlot = 1
            )
        )
    }

    val testSampleJson = remember {
        WebhookJson.encodePrettyTestPayload(
            TestWebhookPayload(
                eventId = "test-550e8400-e29b-41d4-a716-446655440000",
                sender = TestWebhookPayload.DEFAULT_DEMO_SENDER,
                message = TestWebhookPayload.DEFAULT_DEMO_MESSAGE,
                sentAt = "2026-12-27T08:30:00Z"
            )
        )
    }

    val chipColors = bridgeChipColors()

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(
            title = "Webhook Guide",
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("guide_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    androidx.compose.animation.AnimatedVisibility(visible = copiedMessage != null) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = copiedMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                TextButton(onClick = { copiedMessage = null }) {
                                    Text("OK", color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                        }
                    }
                }

                // Request spec card
                item {
                    BridgeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Request Format", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                StatusBadge(label = "POST", color = semantic.primaryAccentText, showDot = false)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = glass.borderSubtle)
                            KeyValueRow("Content-Type", "application/json", monospaceValue = true)
                            KeyValueRow("Event header", "X-SMS-Bridge-Event-ID", monospaceValue = true)
                            KeyValueRow("Auth header", "X-API-Key / Bearer", monospaceValue = true)
                            KeyValueRow("Success code", "HTTP 200–299", monospaceValue = true, valueColor = semantic.delivered)
                            KeyValueRow("Auto retry", "429, 5xx, timeout", valueColor = semantic.pending)
                            KeyValueRow("Deduplicate", "event_id", monospaceValue = true)
                        }
                    }
                }

                // Secure Auth Key Setup Card
                item {
                    BridgeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Custom Key Auth", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                StatusBadge(label = "Optional", color = semantic.delivered, showDot = false)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = glass.borderSubtle)
                            Text(
                                text = "1. Open Webhook → Auth Header → API Key.\n" +
                                    "2. Tap Generate, then Copy Key and Save.\n" +
                                    "3. Store it on your server as WEBHOOK_SECRET.\n" +
                                    "4. Compare using timing-safe equality and return 401 on mismatch.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Header: X-API-Key: <WEBHOOK_SECRET>",
                                    style = MonoTextStyle,
                                    color = semantic.primaryAccentText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // JSON Payload Preview Card
                item {
                    val activeJson = if (payloadTab == PayloadTab.SMS) smsSampleJson else testSampleJson
                    BridgeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("JSON Body", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                TextButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(activeJson))
                                        copiedMessage = "JSON copied"
                                    },
                                    modifier = Modifier.testTag("guide_copy_json_button")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, null, Modifier.size(16.dp), tint = semantic.primaryAccentText)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy", color = semantic.primaryAccentText)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PayloadTab.entries.forEach { tab ->
                                    val selected = payloadTab == tab
                                    FilterChip(
                                        selected = selected,
                                        onClick = { payloadTab = tab },
                                        label = { Text(tab.label) },
                                        colors = chipColors,
                                        border = bridgeChipBorder(selected)
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = activeJson,
                                    style = MonoTextStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(12.dp)
                                )
                            }
                        }
                    }
                }

                // Receiver Setup Code Card
                item {
                    BridgeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Receiver Code", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                TextButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(codeLang.snippet))
                                        copiedMessage = "${codeLang.label} code copied"
                                    },
                                    modifier = Modifier.testTag("guide_copy_code_button")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, null, Modifier.size(16.dp), tint = semantic.primaryAccentText)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy", color = semantic.primaryAccentText)
                                }
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CodeLang.entries.forEach { lang ->
                                    val selected = codeLang == lang
                                    FilterChip(
                                        selected = selected,
                                        onClick = { codeLang = lang },
                                        label = { Text(lang.label) },
                                        colors = chipColors,
                                        border = bridgeChipBorder(selected),
                                        modifier = Modifier.testTag("guide_lang_${lang.name.lowercase()}")
                                    )
                                }
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = codeLang.setupCmd,
                                    style = MonoTextStyle,
                                    color = semantic.delivered,
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = codeLang.snippet,
                                    style = MonoTextStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(12.dp)
                                )
                            }
                        }
                    }
                }

                // Quick Setup Steps
                item {
                    BridgeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Setup Steps", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = "1. Deploy a POST route returning HTTP 200.\n" +
                                    "2. Use HTTPS (or enable LAN toggle for local tests).\n" +
                                    "3. Save the URL in Webhook settings and run Test.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
