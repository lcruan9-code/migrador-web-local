import type { NextConfig } from "next";

// LOCAL_IP é injetado pelo start_portal.bat (detecta o IP da LAN automaticamente)
const localIp = process.env.LOCAL_IP;

const nextConfig: NextConfig = {
  // Libera acesso ao servidor de dev via IP de rede local (192.168.x.x etc.)
  // Next.js 16 (Turbopack) bloqueia qualquer host diferente de localhost por padrão.
  allowedDevOrigins: [
    ...(localIp ? [localIp] : []),
  ],
  // Aumenta limite do body para suportar upload de chunks de 50 MB
  experimental: {
    serverActions: {
      bodySizeLimit: "100mb",
    },
  },
};

export default nextConfig;
