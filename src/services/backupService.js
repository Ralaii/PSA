import api from "./api";

const BASE = "/api/admin/backup";

// ADMIN only: Settings > Backup
export const backupService = {
  info: () => api.get(BASE).then((r) => r.data),

  // Building the ZIP reads every stored file, so allow far longer than the default 5 s.
  download: async () => {
    const res = await api.post(`${BASE}/download`, null, { responseType: "blob", timeout: 10 * 60_000 });
    const name =
      /filename="?([^";]+)"?/.exec(res.headers["content-disposition"] ?? "")?.[1] ?? `psa-backup-${new Date().toISOString().slice(0, 10)}.zip`;
    const url = URL.createObjectURL(res.data);
    const a = document.createElement("a");
    a.href = url;
    a.download = name;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
  },
};
