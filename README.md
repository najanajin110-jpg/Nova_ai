# NOVA AI

NOVA AI is a Persian-first (RTL) multilingual Android WebView app and web interface. The current repository contains a **demo build**, not a production AI assistant.

## Current capabilities

- Persian, English, and German interface.
- Demo chat with clearly labeled prewritten replies.
- Local sample phrase translation (three phrases only).
- User-initiated camera and microphone previews. No recording, speech recognition, image analysis, or upload is implemented.
- Android WebView wrapper with runtime camera/microphone permission handling, file chooser support, safe browsing, and external-link handoff.

## Important limitations

- Chat is not connected to an AI model.
- Translation is not a general-purpose translation service.
- Voice is a microphone preview, not a voice assistant.
- Camera is a live preview, not visual AI.
- The Android app loads the hosted NOVA web preview and therefore requires internet access.
- The debug APK is not a Play Store release. A production release needs a published, stable HTTPS web deployment, production testing, and a securely managed Android signing key.
- Real AI features require a server-side provider integration and a secret API key stored in the hosting provider's secret manager. Never put provider keys in frontend code, this repository, or the APK. Provider usage may incur charges.

## Run the web app locally

Requirements: Node.js and npm.

```sh
npm install
npm run dev
```

Useful checks:

```sh
npm run lint
npm test
npm run build
```

## Build the Android debug APK

The GitHub Actions workflow **Build NOVA AI Android APK** builds the Android WebView wrapper on pushes affecting `android/**` and can also be started manually from the Actions tab.

After a successful run, download the `NOVA-AI-debug-apk` artifact. The APK is a debug build and may need to be allowed for installation from the browser or file manager on the device.

## Project structure

- `src/components/`: UI, app context, and pages
- `src/routes/`: TanStack routes
- `src/lib/nova-demo.ts`: explicit demo chat and translation behavior
- `android/`: Android WebView wrapper
- `.github/workflows/android-apk.yml`: APK build workflow


## Five-adviser AI service (Cloudflare Worker)

The `/team` page can call a separate server-side Worker so the provider key is never shipped to the browser or APK.

1. Install Wrangler on a computer with Node.js: `npm install -g wrangler`.
2. From `workers/nova-ai`, deploy the Worker: `wrangler deploy`.
3. Add the provider key as a Worker secret (never commit it): `wrangler secret put OPENAI_API_KEY`.
4. In the Worker's settings, set `ALLOWED_ORIGIN` to the exact origin hosting NOVA AI. For the current GitHub Pages site, this is `https://najanajin110-jpg.github.io`.
5. Set the public build variable `VITE_NOVA_AI_ENDPOINT` to the deployed Worker URL, then rebuild and redeploy the Pages site.

The Worker uses the OpenAI Responses API and its web-search tool. Provider API usage is billed separately from a ChatGPT subscription. Until a Worker is deployed, the endpoint variable is set, and a valid server secret is configured, the adviser UI will clearly report that the service is not connected. Do not put the API key in `.env`, frontend variables, GitHub source, or the APK.
