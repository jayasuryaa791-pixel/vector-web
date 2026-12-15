/** Print-like colour for each career domain, matching the desktop app. */
export function domainColor(code: string): string {
  switch (code) {
    case 'SOFTWARE': return 'var(--d-software)';
    case 'DATA_AI': return 'var(--d-data)';
    case 'INFRASTRUCTURE': return 'var(--d-infra)';
    case 'SECURITY': return 'var(--d-security)';
    case 'HARDWARE': return 'var(--d-hardware)';
    default: return 'var(--d-product)';
  }
}

export function formatDate(iso: string | null | undefined): string {
  if (!iso) return '';
  const [y, m, d] = iso.split('-').map(Number);
  const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  return `${d} ${months[m - 1]} ${y}`;
}

export function capitalise(s: string): string {
  return s ? s[0].toUpperCase() + s.slice(1) : s;
}
