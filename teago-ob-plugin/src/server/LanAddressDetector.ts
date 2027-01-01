import os from "node:os";

export interface LanAddressCandidate {
  family?: string | number;
  address: string;
  internal?: boolean;
}

const VIRTUAL_IFACE_PATTERN =
  /vethernet|vmware|virtualbox|wsl|hyper-v|docker|loopback|clash|mihomo|meta|sing-box|tailscale|zerotier|wireguard|wintun|utun|tun\d*|tap|nordlynx|openvpn|radmin|hamachi|cscotun|fortinet|anyconnect|sangfor|easytier|parsec/i;

/**
 * 根据网卡列表筛选并排序局域网候选地址（纯函数，便于单测）：
 * 1. 彻底剔除回环、链路本地（169.254.x.x）、代理 fake-ip TUN 网段（198.18.0.0/15）与非私网 IP；
 * 2. 物理网卡优先于虚拟/VPN 网卡（虚拟网卡仅作兜底放在末尾）；
 * 3. 常见局域网网段优先级：192.168.x.x > 10.x.x.x > 172.16-31.x.x。
 */
export function selectCandidateLanUrls(
  interfaces: Record<string, LanAddressCandidate[] | undefined>,
  port: number,
): string[] {
  const preferred: Array<{ url: string; score: number }> = [];
  const virtualFallback: Array<{ url: string; score: number }> = [];

  for (const [ifaceName, addrs] of Object.entries(interfaces)) {
    if (!addrs) continue;
    const isVirtual = VIRTUAL_IFACE_PATTERN.test(ifaceName);
    for (const addr of addrs) {
      const isIpv4 = addr.family === "IPv4" || addr.family === 4;
      if (!isIpv4 || addr.internal) continue;
      const ip = addr.address.trim();
      if (!isUsablePrivateLanIp(ip)) continue;

      const url = `http://${ip}:${port}`;
      const score = lanSegmentRank(ip);
      if (isVirtual) {
        virtualFallback.push({ url, score });
      } else {
        preferred.push({ url, score });
      }
    }
  }

  preferred.sort((a, b) => a.score - b.score);
  virtualFallback.sort((a, b) => a.score - b.score);

  return Array.from(
    new Set([...preferred.map((x) => x.url), ...virtualFallback.map((x) => x.url)]),
  );
}

/**
 * 检测本机局域网候选 IPv4 地址，供生成二维码 `candidateBaseUrls`。
 */
export function detectCandidateLanUrls(port: number): string[] {
  return selectCandidateLanUrls(os.networkInterfaces(), port);
}

function isUsablePrivateLanIp(ip: string): boolean {
  const parts = ip.split(".");
  if (parts.length !== 4) return false;
  const octets = parts.map((p) => Number(p));
  if (octets.some((n) => !Number.isInteger(n) || n < 0 || n > 255)) return false;

  const [a, b] = octets;
  // 排除 169.254.0.0/16 链路本地与 198.18.0.0/15 Clash/Mihomo fake-ip 保留网段
  if (a === 169 && b === 254) return false;
  if (a === 198 && (b === 18 || b === 19)) return false;

  if (a === 192 && b === 168) return true;
  if (a === 10) return true;
  if (a === 172 && b >= 16 && b <= 31) return true;
  return false;
}

function lanSegmentRank(ip: string): number {
  if (ip.startsWith("192.168.")) return 1;
  if (ip.startsWith("10.")) return 2;
  if (ip.startsWith("172.")) return 3;
  return 9;
}
