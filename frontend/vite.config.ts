import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";
import tailwindcss from "@tailwindcss/vite";
import path from "node:path";

// En développement, toutes les requêtes /api et /ws passent par l'API Gateway (port 8087).
// En production (Docker), c'est nginx qui assure ce même proxy : le navigateur reste en même origine.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "");
  const gateway = env.VITE_GATEWAY_URL || "http://localhost:8087";
  const proxy = {
    "/api": { target: gateway, changeOrigin: true },
    "/ws": { target: gateway, changeOrigin: true },
  };
  return {
    plugins: [react(), tailwindcss()],
    resolve: { alias: { "@": path.resolve(__dirname, "./src") } },
    server: { host: "0.0.0.0", port: 5173, proxy },
    preview: { host: "0.0.0.0", port: 4173, proxy },
  };
});
