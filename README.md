# Rajasekar AI – Bestie (MVP)
1. Push this folder to a GitHub repo (branch main). Actions > Build APK > download artifact "bestie-apk".
2. Worker: cd worker; npx wrangler deploy; npx wrangler secret put OPENAI_API_KEY; npx wrangler secret put APP_TOKEN
3. In app: paste Worker URL + APP_TOKEN, tap Pop-up (allow), Usage (allow Bestie), Start.
