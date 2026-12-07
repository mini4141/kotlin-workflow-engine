import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// In development the API is proxied to a local case-service.
export default defineConfig({
  plugins: [react()],
  server: { proxy: { "/api": { target: "http://localhost:18081", rewrite: (p) => p.replace(/^\/api/, "") } } },
});
