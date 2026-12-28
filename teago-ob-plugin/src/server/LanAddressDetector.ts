import os from "node:os";

/**
 * 检测本机局域网候选 IPv4 地址，供生成二维码 `candidateBaseUrls`：
 * 过滤回环与链路本地地址（169.254.x.x），将常见家庭/办公网段（192.168/10/172）排在前面。
 */
export function detectCandidateLanUrls(port: number): string[] {
  const interfaces = os.networkInterfaces();
  const preferred: string[] = [];
  const fallback: string[] = [];

  for (const [ifaceName, addrs] of Object.entries(interfaces)) {
    if (!addrs) continue;
    const isVirtual = /vethernet|vmware|virtualbox|wsl|hyper-v|docker|loopback/i.test(ifaceName);
    for (const addr of addrs) {
      if (addr.family !== "IPv4" || addr.internal) continue;
      if (addr.address.startsWith("169.254.")) continue;
      const url = `http://${addr.address}:${port}`;
      if (!isVirtual && isPrivateLanIp(addr.address)) {
        preferred.push(url);
      } else {
        fallback.push(url);
      }
    }
  }

  return Array.from(new Set([...preferred, ...fallback]));
}

function isPrivateLanIp(ip: string): boolean {
  if (ip.startsWith("192.168.") || ip.startsWith("10.")) return true;
  if (ip.startsWith("172.")) {
    const second = Number(ip.split(".")[1]);
    return second >= 16 && second <= 31;
  }
  return false;
}
