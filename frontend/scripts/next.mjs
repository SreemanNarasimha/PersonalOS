// Runs the Next.js CLI. On machines where Windows Application Control blocks
// the native SWC compiler, it switches to Next's WebAssembly compiler and
// webpack (Turbopack needs the native binary). Elsewhere (Vercel, macOS,
// Linux, unblocked Windows) it runs Next.js unchanged.
import { spawn } from "node:child_process";
import { createRequire } from "node:module";
import path from "node:path";

const require = createRequire(import.meta.url);
const args = process.argv.slice(2);
const env = { ...process.env, NEXT_TELEMETRY_DISABLED: process.env.NEXT_TELEMETRY_DISABLED ?? "1" };

if (process.platform === "win32" && !env.NEXT_TEST_WASM_DIR) {
  let nativeOk = true;
  try {
    require(`@next/swc-win32-${process.arch}-msvc`);
  } catch {
    nativeOk = false;
  }
  if (!nativeOk) {
    env.NEXT_TEST_WASM_DIR = path.dirname(require.resolve("@next/swc-wasm-nodejs/package.json"));
    if (["dev", "build"].includes(args[0]) && !args.includes("--webpack")) args.push("--webpack");
    console.warn(
      "[sreemanos] Native Next.js compiler could not load (blocked by Windows Application Control?). " +
        "Using the WebAssembly compiler with webpack.",
    );
  }
}

const nextBin = path.join(path.dirname(require.resolve("next/package.json")), "dist", "bin", "next");
const child = spawn(process.execPath, [nextBin, ...args], { stdio: "inherit", env });
child.on("exit", (code, signal) => process.exit(code ?? (signal ? 1 : 0)));
